package com.pugroups.charara.logic

/** The size of a pottery level: the jar has `n` by `rows` fields, `big` is the largest shard, `fast` shards sit already, `bands` painted bands that differ, and spare moves. */
class PotCfg(val n: Int, val rows: Int, val big: Int, val fast: Int, val bands: Int, val spare: Int, val seed: Int) {
    companion object {
        val COUNT = GameBoards.POT.size
        fun of(ref: Int): PotCfg { val r = ref.coerceIn(0, COUNT - 1); return plan(GameBoards.hard(r), GameBoards.POT[r]) }

        /** `k` is how hard, 0 to 47. */
        fun plan(k: Int, seed: Int): PotCfg {
            val rows = if (k < 5) 3 else if (k < 22) 4 else 5
            return PotCfg(if (k < 12) 6 else if (k < 30) 7 else 8, rows, if (k < 10) 3 else if (k < 30) 4 else 5, if (k < 5) 1 else if (k < 14) 2 else if (k < 30) 4 else if (k < 40) 3 else 2,
                maxOf(1, rows - k / 12), if (k < 8) 8 else if (k < 20) 9 else if (k < 36) 11 else 10, seed)
        }
    }
}

/** A shard: its fields, counted from its leftmost column and its uppermost row; `bands[i]` is the paint on its i-th row. */
class Shard(val xs: IntArray, val ys: IntArray, val bands: IntArray) { val size get() = xs.size; val w = xs.max() + 1; val h = ys.max() + 1 }

/** `homeX`, `homeY`: where each shard belongs; `fast[i]`: it sits there from the start. Row 0 is the top; the fields go round the jar. */
class PotPuzzle(val cfg: PotCfg, val shards: List<Shard>, val homeX: IntArray, val homeY: IntArray, val fast: BooleanArray) {
    fun band(row: Int) = row % cfg.bands
    val moves = fast.count { !it } + cfg.spare
}

/** The shards of a broken jar: they are not turned, only set in where they fit and where the paint goes on. Taking one out again is free. */
class PotGame(val puzzle: PotPuzzle) {
    private val n = puzzle.cfg.n
    private val rows = puzzle.cfg.rows
    /** The field of each shard's upper left corner (y * n + x), or -1 when it lies on the table. */
    val on = IntArray(puzzle.shards.size) { if (puzzle.fast[it]) puzzle.homeY[it] * n + puzzle.homeX[it] else -1 }
    val pinned = puzzle.fast.copyOf()
    private val who = IntArray(n * rows) { -1 }
    var moved = 0
        private set
    val left get() = puzzle.moves - moved
    val empty get() = who.count { it < 0 }
    val won get() = empty == 0
    val lost get() = !won && left <= 0
    init { for (i in on.indices) if (on[i] >= 0) fill(i, i) }

    fun cells(i: Int, c: Int): List<Int>? { val s = puzzle.shards[i]; val y = c / n; if (y + s.h > rows) return null; return s.xs.indices.map { (y + s.ys[it]) * n + (c % n + s.xs[it]) % n } }
    private fun fill(i: Int, v: Int) { for (c in cells(i, on[i])!!) who[c] = v }
    fun at(c: Int) = who[c]
    fun can(i: Int, c: Int): Boolean {
        if (pinned[i] || c < 0) return false
        val s = puzzle.shards[i]
        val l = cells(i, c) ?: return false
        return l.all { who[it] < 0 || who[it] == i } && (0 until s.h).all { puzzle.band(c / n + it) == s.bands[it] }
    }
    fun put(i: Int, c: Int): Boolean {
        if (won || left <= 0 || pinned[i] || on[i] == c || (c >= 0 && !can(i, c))) return false
        if (on[i] >= 0) fill(i, -1)
        on[i] = c
        if (c >= 0) { fill(i, i); moved++ }
        return true
    }
    /** Sets one more shard where it belongs and fixes it; what was there goes back to the table. Costs no move. Returns the shard, or -1. */
    fun help(): Int {
        fun home(i: Int) = puzzle.homeY[i] * n + puzzle.homeX[i]
        val i = on.indices.filter { !pinned[it] && on[it] != home(it) }.maxByOrNull { puzzle.shards[it].size } ?: return -1
        if (on[i] >= 0) { fill(i, -1); on[i] = -1 }
        for (c in cells(i, home(i))!!) { val w = who[c]; if (w >= 0) { fill(w, -1); on[w] = -1 } }
        on[i] = home(i); fill(i, i); pinned[i] = true
        return i
    }
    fun keep(): Kept? = if (won || lost) null else mapOf("o" to on.toList(), "d" to moved, "p" to Keep.bits(pinned))
    fun resume(j: J) {
        val o = IntArray(on.size); Keep.ints(j["o"], o); val p = BooleanArray(on.size); Keep.bits(j["p"], p)
        for (i in o.indices) if (!puzzle.fast[i] && o[i] >= 0) { require(can(i, o[i])); on[i] = o[i]; fill(i, i) }
        for (i in p.indices) pinned[i] = pinned[i] || p[i]
        moved = j["d"].int
        require(!won && left > 0)
    }
    fun good(k: Kept): Boolean = PotGame(puzzle).also { it.resume(J(k)) }.let { g -> g.on.indices.count { g.on[it] != puzzle.homeY[it] * n + puzzle.homeX[it] } <= g.left }
}

object Pots {
    fun make(cfg: PotCfg): PotPuzzle {
        for (attempt in 0 until 2000) return attempt(cfg, Rng(cfg.seed + attempt * 7919)) ?: continue
        error("no pottery level for seed ${cfg.seed}")
    }

    /** The jar breaks: from a field that is still whole a shard grows, until every field belongs to one. */
    fun attempt(cfg: PotCfg, rng: Rng): PotPuzzle? {
        val n = cfg.n; val rows = cfg.rows
        val who = IntArray(n * rows) { -1 }
        fun near(c: Int): List<Int> { val x = c % n; val y = c / n; return listOfNotNull(if (y > 0) c - n else null, y * n + (x + 1) % n, if (y < rows - 1) c + n else null, y * n + (x + n - 1) % n) }
        val parts = ArrayList<MutableList<Int>>()
        for (c in rng.shuffle((0 until n * rows).toMutableList())) {
            if (who[c] >= 0) continue
            val p = mutableListOf(c); who[c] = parts.size
            val want = 2 + rng.int(cfg.big - 1)
            while (p.size < want) { val to = p.flatMap { near(it) }.filter { who[it] < 0 }; if (to.isEmpty()) break; val t = to[rng.int(to.size)]; who[t] = parts.size; p.add(t) }
            parts.add(p)
        }
        // crumbs join a neighbour
        for (i in parts.indices) if (parts[i].size == 1) { val c = parts[i][0]; val to = near(c).map { who[it] }.filter { parts[it].size in 2..cfg.big }; if (to.isEmpty()) return null; val t = to[rng.int(to.size)]; who[c] = t; parts[t].add(c); parts[i].clear() }
        val all = parts.filter { it.isNotEmpty() }
        if (all.size > 12) return null
        val hx = IntArray(all.size); val hy = IntArray(all.size)
        val shards = all.mapIndexed { i, p ->
            // the leftmost column of a shard that may go over the seam: the one with a free column before it
            val cols = p.map { it % n }.toSet()
            if (cols.size > n / 2) return null
            val x0 = cols.first { (it + n - 1) % n !in cols }; val y0 = p.minOf { it / n }
            hx[i] = x0; hy[i] = y0
            Shard(IntArray(p.size) { (p[it] % n - x0 + n) % n }, IntArray(p.size) { p[it] / n - y0 }, IntArray(p.maxOf { it / n } - y0 + 1) { (y0 + it) % cfg.bands })
        }
        val order = rng.shuffle(all.indices.toMutableList())
        val fast = BooleanArray(all.size); for (i in order.take(cfg.fast)) fast[i] = true
        val o = rng.shuffle(all.indices.toMutableList())
        return PotPuzzle(cfg, o.map { shards[it] }, IntArray(o.size) { hx[o[it]] }, IntArray(o.size) { hy[o[it]] }, BooleanArray(o.size) { fast[o[it]] })
    }
}
