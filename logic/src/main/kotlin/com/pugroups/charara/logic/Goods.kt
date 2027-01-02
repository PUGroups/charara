package com.pugroups.charara.logic

/**
 * The size of a goods level: `shelves` shelves of three places, `threes` sets of three things of `kinds` kinds, `free` empty places in front at the start, `shut` shelves
 * that open only after some threes, and how generous the moves are (`spare`, in tenths of the known way).
 */
class GoodsCfg(val cols: Int, val shelves: Int, val kinds: Int, val threes: Int, val free: Int, val shut: Int, val spare: Int, val seed: Int) {
    companion object {
        /** How many more shelves can be bought. */
        const val MORE = 1
        val COUNT = GameBoards.GOODS.size
        fun of(ref: Int): GoodsCfg { val r = ref.coerceIn(0, COUNT - 1); return plan(GameBoards.hard(r), GameBoards.GOODS[r]) }

        /** `k` is how hard, 0 to 47. */
        fun plan(k: Int, seed: Int): GoodsCfg {
            val cols = if (k < 4) 2 else 3
            val shelves = if (k < 4) 6 else if (k < 14) 9 else if (k < 30) 12 else 15
            val threes = 5 + k * 27 / 47 + (if (k >= 30) 2 else 0)
            return GoodsCfg(cols, shelves, minOf(14, 4 + k * 11 / 47), threes, if (k < 4) 5 else if (k < 14) 6 else if (k < 30) 5 else if (k < 40) 5 else 4,
                if (k < 10) 0 else if (k < 24) 1 else 2, if (k < 8) 11 else if (k < 24) 9 else 7, seed)
        }
    }
}

/** The shelves: `layers[s]` are the rows of three places on shelf s from the front to the back, -1 is an empty place. `shut[s]`: how many threes open the shelf (0: it is open). */
class GoodsPuzzle(val cfg: GoodsCfg, val layers: List<List<IntArray>>, val shut: IntArray, val solution: List<Int>) {
    val things = layers.sumOf { s -> s.sumOf { l -> l.count { it >= 0 } } }
    val moves get() = solution.size + maxOf(6, solution.size * cfg.spare / 10)
}

/**
 * The rules: a thing from the front of a shelf goes to an empty place in front of another one. Three alike on one shelf vanish; a shelf with nothing in front
 * moves its next row up. The level is lost when nothing can be moved, or when the moves are used up.
 */
class GoodsGame(val puzzle: GoodsPuzzle) {
    var shelves = puzzle.layers.size
        private set
    /** The three places in front of every shelf, one shelf after the other. */
    var front = IntArray(shelves * 3) { puzzle.layers[it / 3][0][it % 3] }
        private set
    /** Which row of each shelf stands in front. */
    var row = IntArray(shelves)
        private set
    var threes = 0
        private set
    var moved = 0
        private set
    var left = puzzle.things
        private set

    val won get() = left == 0
    val extra get() = shelves - puzzle.layers.size
    fun rows(s: Int): List<IntArray> = puzzle.layers.getOrNull(s) ?: NONE
    fun shut(s: Int): Int = maxOf(0, (puzzle.shut.getOrNull(s) ?: 0) - threes)
    fun empty(p: Int) = front[p] < 0 && shut(p / 3) == 0
    val room get() = front.indices.count { empty(it) }
    val movesLeft get() = puzzle.moves - moved
    /** Nothing can be moved any more. */
    val full get() = !won && front.indices.none { f -> front[f] >= 0 && shut(f / 3) == 0 && front.indices.any { can(f, it) } }
    val lost get() = !won && (movesLeft <= 0 || full)

    fun addShelf() { front = front.copyOf(front.size + 3).also { it.fill(-1, front.size, it.size) }; row = row.copyOf(shelves + 1); shelves++ }
    fun can(from: Int, to: Int) = from / 3 != to / 3 && front[from] >= 0 && shut(from / 3) == 0 && empty(to)

    /** Moves the thing at place `from` to the empty place `to`. True when it made three alike. */
    fun move(from: Int, to: Int): Boolean {
        val s = to / 3
        front[to] = front[from]; front[from] = -1
        moved++
        val three = front[3 * s] >= 0 && front[3 * s] == front[3 * s + 1] && front[3 * s] == front[3 * s + 2]
        if (three) { front.fill(-1, 3 * s, 3 * s + 3); left -= 3; threes++ }
        next(s); next(from / 3)
        return three
    }
    private fun next(s: Int) {
        if (front[3 * s] >= 0 || front[3 * s + 1] >= 0 || front[3 * s + 2] >= 0 || row[s] + 1 >= rows(s).size) return
        row[s]++
        rows(s)[row[s]].copyInto(front, 3 * s)
    }

    fun copy(): GoodsGame = GoodsGame(puzzle).also { it.shelves = shelves; it.front = front.copyOf(); it.row = row.copyOf(); it.threes = threes; it.moved = moved; it.left = left }

    private fun key(): Long {
        // the places of one shelf are all alike
        var h = 1125899906842597L
        for (s in 0 until shelves) {
            var a = front[3 * s]; var b = front[3 * s + 1]; var c = front[3 * s + 2]
            if (a > b) { val t = a; a = b; b = t }; if (b > c) { val t = b; b = c; c = t }; if (a > b) { val t = a; a = b; b = t }
            h = h * 1000003L + ((a + 1) * 400 + (b + 1) * 20 + c + 1) * 16 + row[s]
        }
        return h
    }

    /** How promising this state looks. */
    private fun worth(): Int {
        val seen = IntArray(20)
        var pairs = 0; var free = 0; var deep = 0
        for (s in 0 until shelves) {
            if (shut(s) > 0) continue
            deep += row[s]
            val a = front[3 * s]; val b = front[3 * s + 1]; val c = front[3 * s + 2]
            if (a >= 0) seen[a]++ else free++; if (b >= 0) seen[b]++ else free++; if (c >= 0) seen[c]++ else free++
            if ((a >= 0 && (a == b || a == c)) || (b >= 0 && b == c)) pairs++
        }
        return threes * 40 + deep * 7 + pairs * 6 + minOf(free, 4) * 3 + free + seen.count { it >= 3 } * 4
    }

    /** The moves (from * 64 + to) to go on with until all is cleared, or null when none were found with `width` states side by side. Moves that are used up do not stop it. */
    fun solve(width: Int): List<Int>? {
        class Node(val g: GoodsGame, val by: Int, val before: Node?) { val worth = g.worth() }
        if (won) return emptyList()
        var beam = listOf(Node(copy(), 0, null))
        val seen = HashSet<Long>()
        repeat(left * 3 + 20) {
            val out = ArrayList<Node>()
            for (n in beam) {
                val g = n.g
                for (to in 0 until g.shelves) {
                    val slot = (3 * to until 3 * to + 3).firstOrNull { g.empty(it) } ?: continue
                    for (from in g.front.indices) {
                        if (!g.can(from, slot)) continue
                        val kind = g.front[from]
                        // onto an empty shelf or to one of its kind; anywhere when it lays something bare
                        val same = (3 * to until 3 * to + 3).any { g.front[it] == kind }
                        val alone = (from / 3 * 3 until from / 3 * 3 + 3).count { g.front[it] >= 0 } == 1
                        if (alone && !same && (3 * to until 3 * to + 3).all { g.front[it] < 0 } && g.row[from / 3] + 1 >= g.rows(from / 3).size) continue
                        val c = g.copy()
                        c.move(from, slot)
                        if (c.full) continue
                        if (!seen.add(c.key())) continue
                        val m = Node(c, from * 64 + slot, n)
                        if (c.won) { val way = ArrayList<Int>(); var x: Node? = m; while (x?.before != null) { way.add(x.by); x = x.before }; return way.reversed() }
                        out.add(m)
                    }
                }
            }
            if (out.isEmpty()) return null
            beam = if (out.size <= width) out else out.sortedByDescending { it.worth }.take(width)
        }
        return null
    }
    /** Looks a little first, then harder. */
    fun way(): List<Int>? = solve(6) ?: solve(40)

    fun keep(): Kept? = if (won || extra > 0 || lost) null else mapOf("d" to moved, "f" to front.toList(), "r" to row.toList(), "h" to threes)
    fun resume(j: J) {
        Keep.ints(j["f"], front); Keep.ints(j["r"], row)
        threes = j["h"].int; moved = j["d"].int
        left = front.count { it >= 0 } + (0 until shelves).sumOf { s -> rows(s).drop(row[s] + 1).sumOf { l -> l.count { it >= 0 } } }
        require(left == puzzle.things - 3 * threes && !lost && !won)
    }
    fun good(k: Kept): Boolean = GoodsGame(puzzle).also { it.resume(J(k)) }.let { g -> g.way()?.let { it.size <= g.movesLeft } ?: false }

    companion object { private val NONE = listOf(IntArray(3) { -1 }) }
}

object GoodsGen {
    fun make(cfg: GoodsCfg): GoodsPuzzle {
        for (attempt in 0 until 400) return attempt(cfg, Rng(cfg.seed + attempt * 7919)) ?: continue
        error("no goods level for seed ${cfg.seed}")
    }

    fun attempt(cfg: GoodsCfg, rng: Rng): GoodsPuzzle? {
        val n = cfg.shelves
        val bag = ArrayList<Int>()
        for (i in 0 until cfg.threes) repeat(3) { bag.add(i % cfg.kinds) }
        rng.shuffle(bag)
        // how many things lie in each row: the front has the free places, the rows behind have two or three things
        val sizes = List(n) { ArrayList<Int>() }
        val gaps = IntArray(n)
        repeat(cfg.free) { while (true) { val s = rng.int(n); if (gaps[s] < 2) { gaps[s]++; break } } }
        var rest = bag.size
        for (s in 0 until n) { val k = minOf(rest, 3 - gaps[s]); sizes[s].add(k); rest -= k }
        while (rest > 0) { val s = rng.int(n); if (sizes[s].size > 4) continue; val k = minOf(rest, if (rng.next() < 0.45) 2 else 3); sizes[s].add(k); rest -= k }
        var at = 0
        val layers = sizes.map { l -> l.map { k ->
            val r = IntArray(3) { -1 }
            val spots = rng.shuffle(mutableListOf(0, 1, 2))
            for (i in 0 until k) r[spots[i]] = bag[at++]
            // three alike never stand together at the start
            if (k == 3 && r[0] == r[1] && r[1] == r[2]) return null
            r
        } }
        if (layers.any { it.isEmpty() }) return null
        val shut = IntArray(n)
        for (i in 0 until cfg.shut) { val s = rng.int(n); if (shut[s] > 0 || gaps[s] > 0) return null; shut[s] = 2 + i * 3 }
        val p = GoodsPuzzle(cfg, layers, shut, emptyList())
        val way = GoodsGame(p).solve(24) ?: return null
        return GoodsPuzzle(cfg, layers, shut, way)
    }
}
