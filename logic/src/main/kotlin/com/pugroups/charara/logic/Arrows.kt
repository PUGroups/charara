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
    /**
     * Builds the maze backwards: every new arrow is laid so that its own way out is clear of the arrows laid before it, so taking
     * them out in the opposite order always works. `fill` is the part of the grid to cover (a lot of arrows cannot be laid, so
     * 0.7 is already dense).
     */
    fun make(w: Int, h: Int, seed: Int, fill: Double = 0.7, minLen: Int = 2, maxLen: Int = 9): ArrowBoard {
        val rng = Rng(seed)
        val occ = BooleanArray(w * h)
        val out = ArrayList<Arrow>()
        var covered = 0
        var attempts = 0
        val limit = w * h * 40
        val want = (w * h * fill).toInt()
        while (attempts < limit && covered < want) {
            attempts++
            // a free start
            var s = -1
            for (k in 0 until 24) { val x = rng.int(w * h); if (!occ[x]) { s = x; break } }
            if (s < 0) continue
            val len = minLen + rng.int(maxLen - minLen + 1)
            val cells = ArrayList<Int>()
            cells.add(s)
            var dir = rng.int(4)
            val inBody = HashSet<Int>()
            inBody.add(s)
            while (cells.size < len) {
                val order = ArrayList<Int>()
                if (rng.next() < 0.55) order.add(dir)
                val others = ArrayList<Int>()
                for (d in 0 until 4) if (d != dir && d != (dir + 2) % 4) others.add(d)
                rng.shuffle(others)
                order.addAll(others)
                if (!order.contains(dir)) order.add(dir)
                var moved = false
                for (d in order) {
                    val cur = cells[cells.size - 1]
                    val r = cur / w + Dirs.DR[d]
                    val c = cur % w + Dirs.DC[d]
                    if (r !in 0 until h || c !in 0 until w) continue
                    val n = r * w + c
                    if (occ[n] || n in inBody) continue
                    cells.add(n); inBody.add(n); dir = d; moved = true
                    break
                }
                if (!moved) break
            }
            // cut it back until the way out is clear
            var take = cells.size
            var arrow: Arrow? = null
            while (take >= minLen) {
                val part = cells.subList(0, take)
                val head = part[take - 1]
                val prev = part[take - 2]
                val d = dirBetween(prev, head, w)
                if (laneClear(head, d, w, h, occ, part.toHashSet())) { arrow = Arrow(out.size, part.toIntArray(), d); break }
                take--
            }
            if (arrow == null) continue
            for (c in arrow.cells) occ[c] = true
            covered += arrow.cells.size
            out.add(arrow)
        }
        return ArrowBoard(w, h, out)
    }

    private fun dirBetween(a: Int, b: Int, w: Int): Int {
        val dr = b / w - a / w
        val dc = b % w - a % w
        return when {
            dr < 0 -> 0
            dc > 0 -> 1
            dr > 0 -> 2
            else -> 3
        }
    }

    private fun laneClear(head: Int, d: Int, w: Int, h: Int, occ: BooleanArray, own: Set<Int>): Boolean {
        var r = head / w + Dirs.DR[d]
        var c = head % w + Dirs.DC[d]
        while (r in 0 until h && c in 0 until w) {
            val n = r * w + c
            if (occ[n] || n in own) return false
            r += Dirs.DR[d]; c += Dirs.DC[d]
        }
        return true
    }
}
