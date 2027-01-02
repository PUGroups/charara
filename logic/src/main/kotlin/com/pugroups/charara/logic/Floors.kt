package com.pugroups.charara.logic

/** The size of a floor level: the hall, how many rolls it is laid out for, and how many more there are than needed. */
class FloorCfg(val w: Int, val h: Int, val rolls: Int, val spare: Int, val seed: Int) {
    companion object {
        val COUNT = GameBoards.FLOOR.size
        fun of(ref: Int): FloorCfg { val r = ref.coerceIn(0, COUNT - 1); return plan(GameBoards.hard(r), GameBoards.FLOOR[r]) }

        /** `k` is how hard, 0 to 47. */
        fun plan(k: Int, seed: Int): FloorCfg = FloorCfg(if (k < 3) 5 else if (k < 12) 6 else if (k < 26) 7 else if (k < 38) 8 else 9, if (k < 3) 6 else if (k < 12) 7 else if (k < 26) 9 else if (k < 38) 10 else 12,
            5 + k * 19 / 47, if (k < 8) 8 else if (k < 20) 6 else if (k < 36) 5 else 4, seed)
    }
}

/** The hall is `w` by `h`, without rows of nothing but wall. `floor[c]`: there is floor, not wall, at cell c. The ball starts at `start`. Directions: 0 up, 1 right, 2 down, 3 left. */
class FloorPuzzle(val cfg: FloorCfg, val w: Int, val h: Int, val floor: BooleanArray, val start: Int, val solution: List<Int>) {
    val cells = floor.count { it }
    val rolls get() = solution.size + cfg.spare
}

/** The ball rolls until a wall stops it, and paints every tile it rolls over. All the floor must be painted before the rolls are used up. */
class FloorGame(val puzzle: FloorPuzzle) {
    private val w = puzzle.w
    private val h = puzzle.h
    var at = puzzle.start
        private set
    val done = BooleanArray(puzzle.floor.size).also { it[puzzle.start] = true }
    var rolled = 0
        private set
    val left get() = puzzle.rolls - rolled
    val bare get() = puzzle.cells - done.count { it }
    val won get() = bare == 0
    val lost get() = !won && left <= 0

    /** The cells over which the ball rolls in direction `d` (none when a wall is right there). */
    fun way(d: Int): List<Int> = Floors.way(puzzle.floor, w, h, at, d)
    fun roll(d: Int): List<Int> {
        if (won || left <= 0) return emptyList()
        val p = way(d)
        if (p.isEmpty()) return p
        for (c in p) done[c] = true
        at = p.last(); rolled++
        return p
    }
    /** The rolls to go on with, or null. */
    fun rest(width: Int = 120): List<Int>? = Floors.solve(puzzle.floor, w, h, at, done, width)

    fun keep(): Kept? = if (won || lost) null else mapOf("a" to at, "d" to rolled, "p" to Keep.bits(done))
    fun resume(j: J) { at = j["a"].int; rolled = j["d"].int; Keep.bits(j["p"], done); require(puzzle.floor[at] && done[at] && done.indices.all { !done[it] || puzzle.floor[it] } && !won && left > 0) }
    fun good(k: Kept): Boolean = FloorGame(puzzle).also { it.resume(J(k)) }.let { g -> (g.rest()?.size ?: 99) <= g.left }
}

object Floors {
    private val DX = intArrayOf(0, 1, 0, -1)
    private val DY = intArrayOf(-1, 0, 1, 0)

    fun way(floor: BooleanArray, w: Int, h: Int, from: Int, d: Int): List<Int> {
        val out = ArrayList<Int>()
        var x = from % w; var y = from / w
        while (true) { x += DX[d]; y += DY[d]; if (x < 0 || y < 0 || x >= w || y >= h || !floor[y * w + x]) return out; out.add(y * w + x) }
    }

    /** Goes on side by side with the `width` states that have painted the most. */
    fun solve(floor: BooleanArray, w: Int, h: Int, from: Int, done: BooleanArray, width: Int): List<Int>? {
        class State(val at: Int, val a: Long, val b: Long, val n: Int, val by: Int, val before: State?)
        fun bits(cells: Iterable<Int>): LongArray { val r = LongArray(2); for (c in cells) r[c shr 6] = r[c shr 6] or (1L shl (c and 63)); return r }
        val all = floor.count { it }
        val d0 = bits(done.indices.filter { done[it] })
        if (done.count { it } == all) return emptyList()
        val ways = HashMap<Int, Pair<LongArray, Int>?>()
        var beam = listOf(State(from, d0[0], d0[1], done.count { it }, -1, null))
        val seen = HashSet<Triple<Int, Long, Long>>()
        repeat(90) {
            val out = ArrayList<State>()
            for (s in beam) for (d in 0..3) {
                val t = ways.getOrPut(s.at * 4 + d) { way(floor, w, h, s.at, d).let { if (it.isEmpty()) null else bits(it) to it.last() } } ?: continue
                val a = s.a or t.first[0]; val b = s.b or t.first[1]
                if (!seen.add(Triple(t.second, a, b))) continue
                val n = State(t.second, a, b, java.lang.Long.bitCount(a) + java.lang.Long.bitCount(b), d, s)
                if (n.n == all) { val r = ArrayList<Int>(); var x: State? = n; while (x?.before != null) { r.add(x.by); x = x.before }; return r.reversed() }
                out.add(n)
            }
            if (out.isEmpty()) return null
            beam = if (out.size <= width) out else out.sortedByDescending { it.n }.take(width)
        }
        return null
    }

    fun make(cfg: FloorCfg): FloorPuzzle {
        for (attempt in 0 until 2000) return attempt(cfg, Rng(cfg.seed + attempt * 7919)) ?: continue
        error("no floor level for seed ${cfg.seed}")
    }

    private fun cut(cfg: FloorCfg, floor: BooleanArray, start: Int, way: List<Int>): FloorPuzzle {
        val all = floor.indices.filter { floor[it] }
        val x0 = all.minOf { it % cfg.w }; val y0 = all.minOf { it / cfg.w }
        val w = all.maxOf { it % cfg.w } - x0 + 1; val h = all.maxOf { it / cfg.w } - y0 + 1
        return FloorPuzzle(cfg, w, h, BooleanArray(w * h) { floor[(it / w + y0) * cfg.w + it % w + x0] }, (start / cfg.w - y0) * w + start % cfg.w - x0, way)
    }

    /** The ball itself lays the hall out: it rolls about in solid stone, and where it stops the stone stays. */
    fun attempt(cfg: FloorCfg, rng: Rng): FloorPuzzle? {
        val w = cfg.w; val h = cfg.h; val n = w * h
        val floor = BooleanArray(n); val wall = BooleanArray(n)
        val start = rng.int(n)
        var at = start; var last = -1
        floor[at] = true
        var made = 0; var tries = 0
        while (made < cfg.rolls && tries++ < cfg.rolls * 12) {
            val d = rng.int(4)
            if (d == last || (last >= 0 && d == (last xor 2) && rng.next() < 0.8)) continue
            // as far as it may go, and the places where it can stop
            var x = at % w; var y = at / w
            val stops = ArrayList<Int>(); var k = 0
            while (true) {
                x += DX[d]; y += DY[d]
                if (x < 0 || y < 0 || x >= w || y >= h || wall[y * w + x]) break
                k++
                val bx = x + DX[d]; val by = y + DY[d]
                if (bx < 0 || by < 0 || bx >= w || by >= h || !floor[by * w + bx]) stops.add(k)
            }
            val fit = stops.filter { it >= 2 || rng.next() < 0.2 }
            if (fit.isEmpty()) continue
            val len = fit[rng.int(fit.size)]
            for (i in 1..len) floor[at + (DX[d] + DY[d] * w) * i] = true
            at += (DX[d] + DY[d] * w) * len
            val bx = at % w + DX[d]; val by = at / w + DY[d]
            if (bx in 0 until w && by in 0 until h) wall[by * w + bx] = true
            last = d; made++
        }
        if (made < cfg.rolls) return null
        val cells = floor.count { it }
        if (cells < n * 2 / 5) return null
        // wherever the ball comes to rest, every tile can still be reached, so there is no dead end
        val stops = ArrayList<Int>(); val index = IntArray(n) { -1 }
        stops.add(start); index[start] = 0
        val to = ArrayList<List<Int>>()
        var i = 0
        while (i < stops.size) { val l = (0..3).mapNotNull { way(floor, w, h, stops[i], it).lastOrNull() }; for (s in l) if (index[s] < 0) { index[s] = stops.size; stops.add(s) }; to.add(l.map { index[it] }); i++ }
        val painted = BooleanArray(n); painted[start] = true
        for (s in stops) for (d in 0..3) for (c in way(floor, w, h, s, d)) painted[c] = true
        if ((0 until n).any { floor[it] && !painted[it] }) return null
        val back = List(stops.size) { ArrayList<Int>() }; for ((a, l) in to.withIndex()) for (b in l) back[b].add(a)
        // the ball must be able to come back to some stop from everywhere: take the first one after the start
        val home = to[0].firstOrNull() ?: return null
        val seen = BooleanArray(stops.size); val q = ArrayDeque<Int>(); q.add(home); seen[home] = true
        while (q.isNotEmpty()) for (b in back[q.removeFirst()]) if (!seen[b]) { seen[b] = true; q.add(b) }
        if (seen.any { !it }) return null
        val reach = BooleanArray(stops.size); q.add(home); reach[home] = true
        while (q.isNotEmpty()) for (b in to[q.removeFirst()]) if (!reach[b]) { reach[b] = true; q.add(b) }
        if ((1 until stops.size).any { !reach[it] }) return null
        val done = BooleanArray(n); done[start] = true
        val way = solve(floor, w, h, start, done, 120) ?: return null
        return if (way.size < cfg.rolls * 3 / 5) null else cut(cfg, floor, start, way)
    }
}
