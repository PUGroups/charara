package com.pugroups.charara.logic

/** Directions of the arrows: 0 up, 1 right, 2 down, 3 left. */
object Dirs {
    val DR = intArrayOf(-1, 0, 1, 0)
    val DC = intArrayOf(0, 1, 0, -1)
}

/** One arrow: the cells it covers from the tail to the head (cell = row * w + column) and where the head points. */
class Arrow(val id: Int, val cells: IntArray, val dir: Int) {
    val head: Int get() = cells[cells.size - 1]
}

/**
 * The arrow maze: arrows lie on a grid; tapping one makes it slide out in the direction its head points, along its own body,
 * if the way from the head to the edge of the board is clear. The arrows are made so that some order of taps frees them all.
 */
class ArrowBoard(val w: Int, val h: Int, val arrows: List<Arrow>) {
    private val gone = BooleanArray(arrows.size)
    private val owner = IntArray(w * h) { -1 }
    var left: Int = arrows.size
        private set

    init { for (a in arrows) for (c in a.cells) owner[c] = a.id }

    fun isGone(id: Int): Boolean = gone[id]
    val solved: Boolean get() = left == 0

    /** The cells in front of the head, up to the border, nearest first. */
    fun lane(a: Arrow): IntArray {
        val out = ArrayList<Int>()
        var r = a.head / w + Dirs.DR[a.dir]
        var c = a.head % w + Dirs.DC[a.dir]
        while (r in 0 until h && c in 0 until w) { out.add(r * w + c); r += Dirs.DR[a.dir]; c += Dirs.DC[a.dir] }
        return out.toIntArray()
    }

    /** The arrow that stands in the way (the nearest one in the lane), or -1 when the way is clear. */
    fun blocker(id: Int): Int {
        for (cell in lane(arrows[id])) { val o = owner[cell]; if (o >= 0 && !gone[o]) return o }
        return -1
    }

    fun canExit(id: Int): Boolean = !gone[id] && blocker(id) < 0

    /** Takes an arrow out when it is free. Returns true when it left. */
    fun exit(id: Int): Boolean {
        if (!canExit(id)) return false
        remove(id)
        return true
    }

    internal fun remove(id: Int): Boolean {
        gone[id] = true
        for (c in arrows[id].cells) owner[c] = -1
        left--
        return true
    }

    fun freeIds(): List<Int> = arrows.indices.filter { canExit(it) }

    /** A free arrow to tap: the one that holds up most of the others. */
    fun hint(): Int {
        var best = -1
        var bestScore = -1
        for (id in freeIds()) {
            var score = 0
            for (o in arrows.indices) if (!gone[o] && o != id && blocker(o) == id) score++
            score = score * 4 + arrows[id].cells.size
            if (score > bestScore) { bestScore = score; best = id }
        }
        return best
    }

    /** The arrow that covers a cell, or -1. */
    fun at(r: Int, c: Int): Int { val o = owner[r * w + c]; return if (o >= 0 && !gone[o]) o else -1 }

    fun filledCells(): Int = owner.count { it >= 0 }
}

/** A play of the arrow maze: three hearts, one lost for every arrow tapped that cannot leave yet. */
class ArrowsGame(val board: ArrowBoard, val maxHearts: Int = 3) {
    sealed class Tap {
        object Nothing : Tap()
        class Out(val id: Int) : Tap()
        class Blocked(val id: Int, val by: Int) : Tap()
    }

    var hearts: Int = maxHearts
        private set
    var mistakes: Int = 0
        private set
    var taps: Int = 0
        private set

    /** Goes on from a kept state: which arrows are out, the hearts and the mistakes so far. */
    fun resume(out: String, left: Int, wrong: Int) {
        val all = BooleanArray(board.arrows.size)
        Keep.bits(J(out), all)
        for (i in all.indices) if (all[i]) board.remove(i)
        hearts = left.coerceIn(1, maxHearts); mistakes = maxOf(0, wrong)
        require(!won)
    }

    val won: Boolean get() = board.solved
    val lost: Boolean get() = hearts <= 0 && !board.solved

    fun tap(id: Int): Tap {
        if (id < 0 || board.isGone(id) || won || lost) return Tap.Nothing
        taps++
        if (board.exit(id)) return Tap.Out(id)
        hearts--
        mistakes++
        return Tap.Blocked(id, board.blocker(id))
    }

    /** 3 stars with all hearts, 2 with two, else 1. */
    fun stars(): Int = when {
        !won -> 0
        mistakes == 0 -> 3
        mistakes == 1 -> 2
        else -> 1
    }
}

object ArrowGen {
    private const val CHOICE = 40

    /**
     * Builds the maze backwards: every new arrow is laid so that its own way out is clear of the arrows laid before it, so taking
     * them out in the opposite order always works. It starts in the middle and prefers to lay an arrow across the way out of others. `fill` is
     * the part of the grid to cover; after that the arrows grow into the gaps, each by up to `grow` cells over `maxLen`.
     */
    fun make(w: Int, h: Int, seed: Int, fill: Double = 0.7, minLen: Int = 2, maxLen: Int = 9, grow: Int = 11): ArrowBoard {
        val rng = Rng(seed)
        val occ = BooleanArray(w * h)
        val out = ArrayList<Arrow>()
        val want = (w * h * fill).toInt()
        var covered = 0
        /** The cells before a head up to the border; null when something stands there. */
        fun way(cell: Int, d: Int): IntArray? {
            val l = ArrayList<Int>()
            var r = cell / w + Dirs.DR[d]; var c = cell % w + Dirs.DC[d]
            while (r in 0 until h && c in 0 until w) { val n = r * w + c; if (occ[n]) return null; l.add(n); r += Dirs.DR[d]; c += Dirs.DC[d] }
            return l.toIntArray()
        }
        // how many arrows that nothing holds up so far have their way out over a cell
        val open = HashMap<Int, IntArray>()
        var misses = 0
        while (covered < want && misses < 60) {
            // a head and the cell behind it, on a clear way out: the ones far from the border first, for they cannot be laid later
            var best: ArrayList<Int>? = null; var bestDir = 0; var bestValue = -1.0
            val over = IntArray(w * h)
            for (l in open.values) for (c in l) over[c]++
            for (k in 0 until CHOICE) {
                val head = rng.int(w * h); val d = rng.int(4)
                val br = head / w - Dirs.DR[d]; val bc = head % w - Dirs.DC[d]
                if (occ[head] || br !in 0 until h || bc !in 0 until w || occ[br * w + bc]) continue
                val lane = way(head, d) ?: continue
                val len = minLen + rng.int(maxLen - minLen + 1)
                val cells = arrayListOf(head, br * w + bc)
                val used = HashSet<Int>(); used.addAll(cells); for (c in lane) used.add(c)
                var dir = (d + 2) % 4
                while (cells.size < len) {
                    val cur = cells.last()
                    val next = (0 until 4).filter { it != (dir + 2) % 4 }.filter { e ->
                        val r = cur / w + Dirs.DR[e]; val c = cur % w + Dirs.DC[e]
                        r in 0 until h && c in 0 until w && !occ[r * w + c] && r * w + c !in used
                    }
                    if (next.isEmpty()) break
                    dir = if (dir in next && rng.next() < 0.55) dir else next[rng.int(next.size)]
                    val n = (cur / w + Dirs.DR[dir]) * w + cur % w + Dirs.DC[dir]
                    cells.add(n); used.add(n)
                }
                if (cells.size < minLen) continue
                val value = lane.size * 1.0 + cells.sumOf { over[it] } * 1.5 + cells.size * 0.5 + rng.next() * 3
                if (value > bestValue) { bestValue = value; best = cells; bestDir = d }
            }
            val b = best
            if (b == null) { misses++; continue }
            misses = 0
            val a = Arrow(out.size, b.reversed().toIntArray(), bestDir)
            for (c in a.cells) occ[c] = true
            covered += a.cells.size
            for (k in open.keys.toList()) if (a.cells.any { it in open[k]!! }) open.remove(k)
            open[a.id] = way(a.head, bestDir)!!
            out.add(a)
        }
        return ArrowBoard(w, h, if (grow > 0) grown(w, h, out, occ, rng, maxLen + grow) else out)
    }

    /**
     * Fills the gaps: the tails grow into free cells, up to `most` cells for an arrow. An arrow leaves before all that were laid earlier, so a tail
     * may only grow where no arrow that was laid later has its way out, nor the arrow itself.
     */
    private fun grown(w: Int, h: Int, arrows: List<Arrow>, occ: BooleanArray, rng: Rng, most: Int): List<Arrow> {
        // the latest arrow whose way out leads over a cell
        val last = IntArray(w * h) { -1 }
        for (a in arrows) {
            var r = a.head / w + Dirs.DR[a.dir]; var c = a.head % w + Dirs.DC[a.dir]
            while (r in 0 until h && c in 0 until w) { last[r * w + c] = maxOf(last[r * w + c], a.id); r += Dirs.DR[a.dir]; c += Dirs.DC[a.dir] }
        }
        val bodies = arrows.map { ArrayList<Int>().apply { for (i in it.cells.indices.reversed()) add(it.cells[i]) } }
        var any = true
        while (any) {
            any = false
            for (a in arrows) {
                val b = bodies[a.id]
                // a few steps at a time, so that all of them get their share
                for (n in 0 until 3) {
                    if (b.size >= most) break
                    val tail = b.last()
                    val open = (0 until 4).mapNotNull { d ->
                        val r = tail / w + Dirs.DR[d]; val c = tail % w + Dirs.DC[d]
                        if (r in 0 until h && c in 0 until w && !occ[r * w + c] && last[r * w + c] < a.id) r * w + c else null
                    }
                    if (open.isEmpty()) break
                    val x = open[rng.int(open.size)]
                    b.add(x); occ[x] = true; any = true
                }
            }
        }
        return arrows.map { Arrow(it.id, bodies[it.id].reversed().toIntArray(), it.dir) }
    }
}
