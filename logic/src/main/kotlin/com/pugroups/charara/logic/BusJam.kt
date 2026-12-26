package com.pugroups.charara.logic

/** A bus on the lot. (x, y) is its top-left cell; `dir` 0 up, 1 right, 2 down, 3 left is where its front looks. */
class Bus(val id: Int, val x: Int, val y: Int, val len: Int, val dir: Int, val color: Int) {
    val seats get() = if (len >= 3) 6 else 4
    val w get() = if (dir % 2 == 1) len else 1
    val h get() = if (dir % 2 == 1) 1 else len
}

/** The size of a bus level. `mix` is how many buses the queue asks for at the same time (never more than the slots). */
class BusCfg(val w: Int, val h: Int, val buses: Int, val colors: Int, val slots: Int, val mix: Int, val seed: Int) {
    companion object {
        /** How many more waiting places can be bought. */
        const val MORE = 2
        private const val FIRST = 22
        val COUNT = FIRST + MoreBoards.BUS.size / 2

        /** Level `ref`: the first 22 grow from easy to hard, the ones after them are listed in MoreBoards. */
        fun of(ref: Int): BusCfg {
            val r = ref.coerceIn(0, COUNT - 1)
            return if (r < FIRST) plan(r, MoreBoards.BUS_FIRST[r * 2 + 1]) else plan(MoreBoards.BUS[(r - FIRST) * 2], MoreBoards.BUS[(r - FIRST) * 2 + 1])
        }

        /** `k` is how hard, 0 to 21. */
        fun plan(k: Int, seed: Int): BusCfg {
            return BusCfg(
                w = if (k < 4) 5 else if (k < 12) 6 else 7,
                h = if (k < 4) 6 else if (k < 12) 7 else 8,
                buses = 7 + k * 11 / (FIRST - 1),
                colors = 3 + minOf(3, k / 5),
                slots = 3,
                mix = if (k < 5) 2 else 3,
                seed = seed
            )
        }
    }
}

/** What the generator makes: the lot, the queue of passengers (their colors) and one order of taps that wins. */
class BusPuzzle(val cfg: BusCfg, val buses: List<Bus>, val queue: List<Int>, val solution: List<Int>)

/** One passenger getting on: the bus, its slot, the seat taken, and whether the bus is now full and leaves. */
class Boarding(val bus: Bus, val slot: Int, val seat: Int, val departed: Boolean)

/** The rules: a bus drives off the lot when the way in front of it is clear and a waiting slot is free. */
class BusGame(val puzzle: BusPuzzle) {
    val cfg = puzzle.cfg
    private val onLot = BooleanArray(puzzle.buses.size) { true }
    var slots = arrayOfNulls<Bus>(cfg.slots)
        private set
    private val filled = IntArray(puzzle.buses.size)
    private var next = 0

    val left get() = puzzle.queue.size - next
    val won get() = left == 0
    fun waiting(n: Int): List<Int> = puzzle.queue.subList(next, minOf(puzzle.queue.size, next + n))
    fun isOnLot(id: Int) = onLot[id]
    fun taken(id: Int) = filled[id]
    /** One more waiting place. */
    fun addSlot() { slots = slots.copyOf(slots.size + 1) }
    val used get() = slots.count { it != null }

    /** Is the way from the front of the bus to the edge of the lot empty? */
    fun clear(id: Int): Boolean {
        val b = puzzle.buses[id]
        return puzzle.buses.none { o -> o.id != id && onLot[o.id] && inLane(b, o) }
    }

    /** Sends the bus to the first free slot; returns the slot, or -1 when it cannot go. */
    fun tap(id: Int): Int {
        if (!onLot[id] || !clear(id)) return -1
        val s = slots.indexOfFirst { it == null }
        if (s < 0) return -1
        onLot[id] = false
        slots[s] = puzzle.buses[id]
        return s
    }

    /** The first passenger gets on a waiting bus of his color, if there is one. */
    fun board(): Boarding? {
        if (won) return null
        val color = puzzle.queue[next]
        val s = slots.indexOfFirst { it != null && it.color == color }
        if (s < 0) return null
        val b = slots[s]!!
        val seat = filled[b.id]++
        next++
        val full = filled[b.id] >= b.seats
        if (full) slots[s] = null
        return Boarding(b, s, seat, full)
    }

    /** Every slot is taken and the first passenger fits none of them. */
    val lost: Boolean
        get() = !won && slots.all { it != null } && slots.none { it!!.color == puzzle.queue[next] }

    /** The state to go on from later; null when it only fits into places that were bought (or all is done). */
    fun keep(): Kept? {
        val here = slots.filterNotNull().map { it.id }
        if (won || here.size > cfg.slots) return null
        if (here.size == cfg.slots && here.none { puzzle.buses[it].color == puzzle.queue[next] }) return null
        return mapOf("d" to onLot.count { !it }, "o" to Keep.bits(onLot), "f" to filled.toList(), "s" to here, "n" to next)
    }

    fun resume(j: J) {
        Keep.bits(j["o"], onLot); Keep.ints(j["f"], filled)
        slots = arrayOfNulls(cfg.slots)
        val here = Keep.ints(j["s"])
        require(here.size <= slots.size)
        for ((i, id) in here.withIndex()) slots[i] = puzzle.buses[id]
        next = j["n"].int
        require(next in 0 until puzzle.queue.size && filled.sum() == next)
    }

    fun good(k: Kept): Boolean = BusGame(puzzle).also { it.resume(J(k)) }.solve(1500) != null

    fun copy(): BusGame {
        val g = BusGame(puzzle)
        onLot.copyInto(g.onLot); filled.copyInto(g.filled)
        g.slots = slots.copyOf(); g.next = next
        return g
    }

    /** The buses to send from here on, in order, so that everybody gets on; null when no way was found within `limit` steps. */
    fun solve(limit: Int = 4000): List<Int>? {
        val seen = HashSet<String>()
        val path = ArrayList<Int>()
        fun go(g: BusGame): Boolean {
            while (g.board() != null) { }
            if (g.won) return true
            if (g.used == g.slots.size) return false
            if (seen.size > limit || !seen.add(String(CharArray(puzzle.buses.size) { if (g.onLot[it]) '1' else '0' }))) return false
            // when its color is wanted: a bus that nobody near the front wants only takes up a place
            val wanted = IntArray(16) { 99 }
            for ((k, c) in g.waiting(24).withIndex()) if (wanted[c] == 99) wanted[c] = k
            val open = puzzle.buses.filter { g.onLot[it.id] && g.clear(it.id) }
            for (b in open.sortedBy { b -> wanted[b.color] * 4 - puzzle.buses.count { o -> g.onLot[o.id] && inLane(o, b) } }) {
                val c = g.copy()
                c.tap(b.id)
                path.add(b.id)
                if (go(c)) return true
                path.removeAt(path.lastIndex)
            }
            return false
        }
        return if (go(copy())) path else null
    }

    /** The fewest more places, up to `most`, with which everybody can still get on; 0 when that was not found. */
    fun rescue(most: Int): Int = (1..most).firstOrNull { n -> copy().also { g -> repeat(n) { g.addSlot() } }.solve(1500) != null } ?: 0

    /** The bus to send next, or -1 when there is no way out from here. */
    fun hint(): Int = if (won || used == slots.size) -1 else solve()?.firstOrNull() ?: -1

    companion object {
        /** Does `o` stand somewhere in front of `b`? */
        fun inLane(b: Bus, o: Bus): Boolean {
            val sameColumn = b.x >= o.x && b.x < o.x + o.w
            val sameRow = b.y >= o.y && b.y < o.y + o.h
            return when (b.dir) {
                0 -> sameColumn && o.y < b.y
                1 -> sameRow && o.x >= b.x + b.w
                2 -> sameColumn && o.y >= b.y + b.h
                else -> sameRow && o.x < b.x
            }
        }
    }
}

object BusGen {
    /** A level that can always be won: the same config gives the same level. */
    fun make(cfg: BusCfg): BusPuzzle {
        for (attempt in 0 until 200) {
            val p = build(cfg, Rng(cfg.seed + attempt * 7919))
            if (p != null && wins(p)) return p
        }
        error("no bus level for seed ${cfg.seed}")
    }

    /** Plays the stored order, tapping the next bus only when nobody can board. */
    fun wins(p: BusPuzzle): Boolean {
        val g = BusGame(p)
        var i = 0
        while (!g.won) {
            if (g.board() != null) continue
            if (i >= p.solution.size || g.tap(p.solution[i++]) < 0) return false
        }
        return true
    }

    /**
     * Buses are put on the lot one at a time, each with a clear way past those already there, so taking them off in the reverse
     * order always works. Of a few places the one that shuts in the most earlier buses is kept.
     */
    private fun build(cfg: BusCfg, rng: Rng): BusPuzzle? {
        val placed = ArrayList<Bus>()
        fun pick(n: Int) = minOf(n - 1, (rng.next() * n).toInt())
        for (id in 0 until cfg.buses) {
            val color = if (id < cfg.colors) id else pick(cfg.colors)
            var best: Bus? = null
            var bestScore = -1
            var found = 0
            var tries = 0
            while (found < 6 && tries++ < 400) {
                val len = if (rng.next() < 0.25) 3 else 2
                val dir = pick(4)
                val bw = if (dir % 2 == 1) len else 1
                val bh = if (dir % 2 == 1) 1 else len
                val b = Bus(id, pick(cfg.w - bw + 1), pick(cfg.h - bh + 1), len, dir, color)
                val overlaps = placed.any { o -> b.x < o.x + o.w && o.x < b.x + b.w && b.y < o.y + o.h && o.y < b.y + b.h }
                if (overlaps || placed.any { BusGame.inLane(b, it) }) continue
                found++
                val score = placed.count { BusGame.inLane(it, b) }
                if (score > bestScore) { best = b; bestScore = score }
            }
            placed.add(best ?: return null)
        }
        val solution = placed.indices.reversed().toList()
        val queue = ArrayList<Int>()
        val open = ArrayList<IntArray>()          // color, seats still wanted
        var i = 0
        while (i < solution.size || open.isNotEmpty()) {
            while (open.size < cfg.mix && i < solution.size) {
                val b = placed[solution[i++]]
                open.add(intArrayOf(b.color, b.seats))
            }
            val k = pick(open.size)
            queue.add(open[k][0])
            if (--open[k][1] == 0) open.removeAt(k)
        }
        return BusPuzzle(cfg, placed, queue, solution)
    }
}
