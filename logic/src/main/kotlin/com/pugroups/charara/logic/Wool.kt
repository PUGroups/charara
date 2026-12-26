package com.pugroups.charara.logic

/** `shape` is the knitted thing (see WoolShapes), `boxes` how many boxes of three its wool fills. */
class WoolCfg(val shape: Int, val boxes: Int, val colors: Int, val loose: Int, val seed: Int) {
    companion object {
        private const val FIRST = 22
        val COUNT = FIRST + MoreBoards.WOOL.size / 2
        /** Boxes that stand open side by side, balls in a box, and pegs for wool that has no box yet. */
        const val OPEN = 2
        const val BOX = 3
        const val PEGS = 2
        /** How many more pegs can be bought. */
        const val MORE = 2
        fun of(ref: Int): WoolCfg { val r = ref.coerceIn(0, COUNT - 1); return if (r < FIRST) plan(r, MoreBoards.WOOL_FIRST[r * 2 + 1]) else plan(MoreBoards.WOOL[(r - FIRST) * 2], MoreBoards.WOOL[(r - FIRST) * 2 + 1], true) }
        fun plan(k: Int, seed: Int, more: Boolean = false): WoolCfg {
            return WoolCfg(if (more) seed % WoolShapes.ALL.size else k % 6, 4 + k * 8 / (FIRST - 1), minOf(3 + k / 4, 7), if (k < 2) 0 else 1, seed)
        }
    }
}

/**
 * A knitted piece: a round body about an upright line through (x, z), from `y0` up to `y1`, whose radius is `r0` below, `r1`
 * above, and swells by `belly` between them.
 */
class WoolPart(val x: Float, val z: Float, val y0: Float, val y1: Float, val r0: Float, val r1: Float, val belly: Float)

object WoolShapes {
    private fun p(y0: Double, y1: Double, r0: Double, r1: Double, belly: Double, x: Double = 0.0, z: Double = 0.0) =
        WoolPart(x.toFloat(), z.toFloat(), y0.toFloat(), y1.toFloat(), r0.toFloat(), r1.toFloat(), belly.toFloat())

    val ALL: List<List<WoolPart>> = listOf(
        // an ice cream in a cone
        listOf(p(-1.35, -0.5, 0.32, 0.56, 0.0), p(-0.5, -0.28, 0.66, 0.68, 0.06), p(-0.28, 0.06, 0.56, 0.52, 0.12), p(0.06, 0.36, 0.48, 0.42, 0.11), p(0.36, 0.62, 0.38, 0.3, 0.1), p(0.62, 1.0, 0.24, 0.02, 0.06), p(0.1, 0.46, 0.02, 0.02, 0.18, 0.62, 0.3)),
        // a lantern
        listOf(p(-1.25, -1.0, 0.6, 0.5, 0.04), p(-1.0, -0.45, 0.42, 0.62, 0.06), p(-0.45, 0.15, 0.62, 0.62, 0.1), p(0.15, 0.55, 0.62, 0.4, 0.08), p(0.55, 0.75, 0.52, 0.5, 0.04), p(0.75, 1.1, 0.4, 0.05, 0.06), p(1.08, 1.32, 0.02, 0.02, 0.13)),
        // a cake with candles
        listOf(p(-1.0, -0.45, 0.95, 0.95, 0.04), p(-0.45, 0.0, 0.76, 0.76, 0.04), p(0.0, 0.4, 0.55, 0.55, 0.04), p(0.4, 0.85, 0.08, 0.08, 0.03, -0.3, 0.12), p(0.4, 0.85, 0.08, 0.08, 0.03, 0.3, 0.12), p(0.4, 0.95, 0.08, 0.08, 0.03, 0.0, -0.28), p(0.4, 0.68, 0.02, 0.02, 0.16, 0.0, 0.08)),
        // a jar
        listOf(p(-1.2, -1.0, 0.45, 0.42, 0.03), p(-1.0, -0.6, 0.45, 0.72, 0.05), p(-0.6, -0.1, 0.74, 0.8, 0.07), p(-0.1, 0.35, 0.78, 0.5, 0.08), p(0.35, 0.7, 0.32, 0.32, 0.0), p(0.7, 0.92, 0.42, 0.46, 0.05), p(0.92, 1.2, 0.3, 0.05, 0.08)),
        // a palm in a pot
        listOf(p(-1.3, -0.8, 0.4, 0.56, 0.0), p(-0.8, -0.62, 0.64, 0.64, 0.04), p(-0.62, -0.2, 0.2, 0.18, 0.04), p(-0.2, 0.2, 0.18, 0.16, 0.04), p(0.2, 0.55, 0.16, 0.15, 0.04), p(0.5, 0.86, 0.3, 0.62, 0.14), p(0.86, 1.2, 0.56, 0.06, 0.12), p(0.3, 0.52, 0.02, 0.02, 0.13, 0.26, 0.24), p(0.3, 0.52, 0.02, 0.02, 0.13, -0.26, 0.2)),
        // a dome with a finial
        listOf(p(-1.2, -0.85, 0.95, 0.95, 0.02), p(-0.85, -0.35, 0.78, 0.78, 0.03), p(-0.35, -0.15, 0.86, 0.86, 0.03), p(-0.15, 0.3, 0.68, 0.78, 0.1), p(0.3, 0.7, 0.78, 0.46, 0.1), p(0.7, 1.0, 0.44, 0.04, 0.06), p(1.0, 1.3, 0.05, 0.02, 0.07)),
        // a spinning top
        listOf(p(-1.3, -0.95, 0.03, 0.14, 0.02), p(-0.95, -0.45, 0.16, 0.7, 0.08), p(-0.45, -0.1, 0.78, 0.86, 0.06), p(-0.1, 0.25, 0.84, 0.6, 0.08), p(0.25, 0.5, 0.5, 0.2, 0.06), p(0.5, 0.95, 0.13, 0.11, 0.0), p(0.95, 1.2, 0.05, 0.03, 0.14)),
        // a stack of cushions
        listOf(p(-1.2, -0.75, 0.75, 0.75, 0.14), p(-0.75, -0.35, 0.68, 0.68, 0.13), p(-0.35, 0.05, 0.6, 0.6, 0.12), p(0.05, 0.4, 0.52, 0.52, 0.11), p(0.4, 0.72, 0.42, 0.42, 0.1), p(0.72, 1.0, 0.32, 0.3, 0.09), p(1.0, 1.24, 0.02, 0.02, 0.13)),
        // an hourglass
        listOf(p(-1.25, -1.05, 0.72, 0.72, 0.03), p(-1.05, -0.55, 0.58, 0.5, 0.06), p(-0.55, -0.05, 0.48, 0.13, 0.02), p(-0.05, 0.1, 0.18, 0.18, 0.04), p(0.1, 0.6, 0.13, 0.48, 0.02), p(0.6, 1.05, 0.5, 0.58, 0.06), p(1.05, 1.25, 0.72, 0.72, 0.03)),
        // a hat with a bobble
        listOf(p(-0.95, -0.6, 0.98, 0.95, 0.06), p(-0.6, -0.25, 0.86, 0.84, 0.03), p(-0.25, 0.1, 0.84, 0.76, 0.03), p(0.1, 0.42, 0.76, 0.6, 0.04), p(0.42, 0.72, 0.6, 0.12, 0.08), p(0.66, 1.1, 0.02, 0.02, 0.26)),
        // a lighthouse
        listOf(p(-1.3, -1.05, 0.82, 0.78, 0.03), p(-1.05, -0.6, 0.52, 0.48, 0.0), p(-0.6, -0.15, 0.48, 0.42, 0.0), p(-0.15, 0.3, 0.42, 0.36, 0.0), p(0.3, 0.46, 0.5, 0.5, 0.02), p(0.46, 0.8, 0.27, 0.27, 0.0), p(0.8, 1.15, 0.42, 0.04, 0.03)),
        // a goblet
        listOf(p(-1.2, -1.02, 0.62, 0.56, 0.03), p(-1.02, -0.85, 0.36, 0.2, 0.02), p(-0.85, -0.3, 0.12, 0.12, 0.05), p(-0.3, -0.12, 0.24, 0.3, 0.04), p(-0.12, 0.35, 0.3, 0.7, 0.08), p(0.35, 0.8, 0.72, 0.68, 0.05), p(0.8, 0.98, 0.76, 0.78, 0.03), p(0.92, 1.2, 0.02, 0.02, 0.19, -0.3, 0.1), p(0.92, 1.2, 0.02, 0.02, 0.19, 0.28, 0.05))
    )
}

/** `layers[p]` are the colours of part p from the outside in; `queue` the colours of the boxes in the order they come. */
class WoolPuzzle(val cfg: WoolCfg, val layers: List<IntArray>, val queue: IntArray, val solution: List<Int>) {
    val parts get() = WoolShapes.ALL[cfg.shape]
}

/** Where a thread went: to a box (its place among the open ones and the peg in it) or to a waiting peg. */
class WoolMove(val part: Int, val color: Int, val box: Int, val peg: Int, val done: List<Int>)

/**
 * Tapping a part winds off its outermost thread. It goes to an open box of its colour, or else to a waiting peg. A box with three
 * is taken away and the next one comes, which takes the waiting threads of its colour. The game is lost when all
 * pegs are full and no thread that can be reached has an open box.
 */
class WoolGame(val puzzle: WoolPuzzle) {
    val peeled = IntArray(puzzle.layers.size)
    /** The open boxes: which one of the queue stands in each place (-1: none), and how much is in it. */
    val open = IntArray(WoolCfg.OPEN) { if (it < puzzle.queue.size) it else -1 }
    val filled = IntArray(WoolCfg.OPEN)
    private var next = WoolCfg.OPEN
    val waiting = ArrayList<Int>()
    var pegs = WoolCfg.PEGS
    val boxesLeft get() = open.count { it >= 0 } + puzzle.queue.size - minOf(next, puzzle.queue.size)
    val won get() = puzzle.layers.indices.all { peeled[it] >= puzzle.layers[it].size } && waiting.isEmpty()
    val total get() = puzzle.layers.sumOf { it.size }
    val done get() = peeled.sum() - waiting.size

    fun color(part: Int) = puzzle.layers[part].getOrElse(peeled[part]) { -1 }
    fun boxFor(color: Int) = open.indices.firstOrNull { open[it] >= 0 && puzzle.queue[open[it]] == color } ?: -1
    val lost get() = !won && waiting.size >= pegs && puzzle.layers.indices.none { color(it).let { c -> c >= 0 && boxFor(c) >= 0 } }

    fun tap(part: Int): WoolMove? {
        val c = color(part)
        if (c < 0) return null
        val b = boxFor(c)
        if (b < 0) {
            if (waiting.size >= pegs) return null
            peeled[part]++
            done0.add(part)
            waiting.add(c)
            return WoolMove(part, c, -1, waiting.size - 1, emptyList())
        }
        peeled[part]++
        done0.add(part)
        val peg = filled[b]
        filled[b]++
        return WoolMove(part, c, b, peg, settle())
    }

    /** Full boxes go, new ones come and take what waits for them. Returns the boxes (numbers in the queue) that went. */
    private fun settle(): List<Int> {
        val gone = ArrayList<Int>()
        var again = true
        while (again) {
            again = false
            for (b in open.indices) {
                if (open[b] < 0) continue
                while (filled[b] < WoolCfg.BOX && waiting.remove(puzzle.queue[open[b]] as Any)) filled[b]++
                if (filled[b] < WoolCfg.BOX) continue
                gone.add(open[b])
                open[b] = if (next < puzzle.queue.size) next++ else -1
                filled[b] = 0
                again = true
            }
        }
        return gone
    }

    fun copy(): WoolGame {
        val g = WoolGame(puzzle)
        peeled.copyInto(g.peeled); open.copyInto(g.open); filled.copyInto(g.filled); g.next = next; g.waiting.addAll(waiting); g.pegs = pegs
        return g
    }

    /** The fewest more pegs, up to `most`, with which the wool can still be sorted; 0 when that was not found. */
    fun rescue(most: Int): Int = (1..most).firstOrNull { n -> copy().also { it.pegs += n }.solve(1500) != null } ?: 0

    /** The pieces that were unravelled, in order. */
    private val done0 = ArrayList<Int>()

    /** The state to go on from later; null when it only fits on pegs that were bought (or all is done). */
    fun keep(): Kept? = if (won || waiting.size > WoolCfg.PEGS || copy().also { it.pegs = WoolCfg.PEGS }.lost) null
        else mapOf("d" to done0.size, "l" to done0.toList())

    fun resume(j: J) {
        val list = Keep.ints(j["l"])
        // it may have been played with more pegs than there are now
        pegs = WoolCfg.PEGS + WoolCfg.MORE
        for (p in list) require(p in peeled.indices && tap(p) != null)
        pegs = WoolCfg.PEGS
        require(!won && waiting.size <= pegs)
    }

    fun good(k: Kept): Boolean = WoolGame(puzzle).also { it.resume(J(k)) }.solve(1500) != null

    fun solve(limit: Int = 4000): List<Int>? {
        val seen = HashSet<String>()
        val path = ArrayList<Int>()
        fun go(g: WoolGame): Boolean {
            if (g.won) return true
            // the boxes follow from what was wound off, but which of two boxes of one colour was filled first does not matter
            if (seen.size > limit || !seen.add(g.peeled.joinToString(",") + "|" + g.open.joinToString(","))) return false
            val order = g.peeled.indices.filter { g.color(it) >= 0 }.sortedByDescending { p ->
                val b = g.boxFor(g.color(p))
                val under = puzzle.layers[p].getOrElse(g.peeled[p] + 1) { -1 }
                (if (b >= 0) 100 + g.filled[b] * 10 else 0) + (if (under >= 0 && g.boxFor(under) >= 0) 5 else 0)
            }
            for (p in order) {
                val c = g.copy()
                c.tap(p) ?: continue
                path.add(p)
                if (go(c)) return true
                path.removeAt(path.lastIndex)
            }
            return false
        }
        return if (go(copy())) path else null
    }
}

object WoolGen {
    fun make(cfg: WoolCfg): WoolPuzzle {
        for (attempt in 0 until 3000) build(cfg, Rng(cfg.seed + attempt * 7919))?.let { return it }
        error("no wool level for seed ${cfg.seed}")
    }

    private fun build(cfg: WoolCfg, rng: Rng): WoolPuzzle? {
        val parts = WoolShapes.ALL[cfg.shape]
        val n = cfg.boxes * WoolCfg.BOX
        // every part has at least one layer; the big ones get the rest
        val size = IntArray(parts.size) { 1 }
        var more = n - parts.size
        val most = if (n <= parts.sumOf { if (it.x != 0f) 2 else 6 as Int }) 6 else 8
        while (more > 0) {
            val p = rng.int(parts.size)
            if (parts[p].x != 0f && size[p] >= 2) continue
            if (size[p] >= most) continue
            size[p]++; more--
        }
        val queue = IntArray(cfg.boxes)
        for (i in queue.indices) do queue[i] = rng.int(cfg.colors) while (i > 0 && queue[i] == queue[i - 1])
        // the order in which the layers are wound off, each given the colour of a box that is open then or comes soon
        val need = IntArray(cfg.boxes) { WoolCfg.BOX }
        val layers = parts.indices.map { IntArray(size[it]) }
        val at = IntArray(parts.size)
        val order = ArrayList<Int>()
        repeat(n) {
            val choice = parts.indices.filter { at[it] < size[it] }
            val p = choice[rng.int(choice.size)]
            val unfilled = queue.indices.filter { need[it] > 0 }
            val early = unfilled.drop(WoolCfg.OPEN).take(2)
            val ahead = unfilled.drop(WoolCfg.OPEN).sumOf { b -> WoolCfg.BOX - need[b] }
            val b = if (early.isNotEmpty() && ahead < cfg.loose && rng.next() < 0.4) early[rng.int(early.size)] else unfilled.take(WoolCfg.OPEN).let { it[rng.int(it.size)] }
            need[b]--
            layers[p][at[p]++] = queue[b]
            order.add(p)
        }
        // two layers of one colour on each other could not be told apart
        if (layers.any { l -> (1 until l.size).any { l[it] == l[it - 1] } }) return null
        // pieces one on the other should differ, or the thing looks like a lump
        val tower = parts.indices.filter { parts[it].x == 0f && parts[it].z == 0f }
        if ((1 until tower.size).count { layers[tower[it]][0] == layers[tower[it - 1]][0] } > 1) return null
        val puzzle = WoolPuzzle(cfg, layers, queue, order)
        val g = WoolGame(puzzle)
        for (p in order) g.tap(p) ?: return null
        return if (g.won) puzzle else null
    }
}
