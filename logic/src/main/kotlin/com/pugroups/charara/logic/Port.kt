package com.pugroups.charara.logic

/** The size of a port level: `half` places on each side of the mast, `high` boxes above each other, `piles` on the quay with `boxes` in all, up to `heavy` tons each, how far the ship may lean, and spare moves. */
class PortCfg(val half: Int, val high: Int, val piles: Int, val boxes: Int, val heavy: Int, val lean: Int, val spare: Int, val seed: Int) {
    companion object {
        val COUNT = GameBoards.PORT.size
        fun of(ref: Int): PortCfg { val r = ref.coerceIn(0, COUNT - 1); return plan(GameBoards.hard(r), GameBoards.PORT[r]) }

        /** `k` is how hard, 0 to 47. */
        fun plan(k: Int, seed: Int): PortCfg { val boxes = 3 + k * 7 / 47; val heavy = 3 + k * 6 / 47
            return PortCfg(if (k < 6) 2 else 3, if (k < 24) 2 else 3, if (k < 10) 2 else if (k < 30) 3 else 4, boxes, heavy, heavy * (if (k < 16) 2 else 1) + (if (k < 30) 2 else 1), if (k < 8) 7 else if (k < 20) 6 else if (k < 36) 5 else 4, seed) }
    }
}

/** Box b weighs `tons[b]`; `piles[p]` are the boxes of a pile from the bottom to the top. */
class PortPuzzle(val cfg: PortCfg, val tons: IntArray, val piles: List<List<Int>>, val solution: List<Int>) { val moves = tons.size + cfg.spare }

/**
 * Boxes go from the top of a pile on the quay onto the ship. A box of w tons at place a (…-2, -1, 1, 2…) pulls with w times a; when that comes to more than `lean`
 * the crane takes the box back, and the move is lost. All boxes aboard and nothing pulls: the ship sails. Taking the top box of a place back to its pile is free.
 */
class PortGame(val puzzle: PortPuzzle) {
    val cfg = puzzle.cfg
    val places = cfg.half * 2
    val quay = puzzle.piles.map { ArrayList(it) }
    val deck = List(places) { ArrayList<Int>() }
    private val from = IntArray(puzzle.tons.size) { b -> puzzle.piles.indexOfFirst { b in it } }
    /** The boxes aboard in the order in which they came. */
    val order = ArrayList<Int>()
    var moved = 0
        private set
    val left get() = puzzle.moves - moved
    /** How far from the mast place s is, to the right. */
    fun arm(s: Int) = if (s < cfg.half) s - cfg.half else s - cfg.half + 1
    val pull get() = deck.indices.sumOf { s -> deck[s].sumOf { puzzle.tons[it] } * arm(s) }
    val aboard get() = deck.sumOf { it.size }
    val won get() = quay.all { it.isEmpty() } && pull == 0
    val lost get() = !won && left <= 0
    fun pile(b: Int) = from[b]

    fun can(p: Int, s: Int) = !won && left > 0 && quay[p].isNotEmpty() && deck[s].size < cfg.high
    /** False when the ship would lean too far: the box stays where it was, but the move is used. */
    fun load(p: Int, s: Int): Boolean {
        require(can(p, s))
        moved++
        val b = quay[p].last()
        if (kotlin.math.abs(pull + puzzle.tons[b] * arm(s)) > cfg.lean) return false
        quay[p].removeAt(quay[p].lastIndex); deck[s].add(b); order.add(b)
        return true
    }
    fun canBack(s: Int): Boolean = !won && left > 0 && deck[s].isNotEmpty() && kotlin.math.abs(pull - puzzle.tons[deck[s].last()] * arm(s)) <= cfg.lean
    fun back(s: Int): Boolean { if (!canBack(s)) return false; val b = deck[s].removeAt(deck[s].lastIndex); order.remove(b); quay[from[b]].add(b); return true }

    /** The loads to go on with (pile * 100 + place), or null when a box must come back first. */
    fun rest(): List<Int>? {
        val dead = HashSet<List<Int>>()
        val q = quay.map { it.toIntArray() }; val top = IntArray(q.size) { q[it].size }; val high = IntArray(places) { deck[it].size }
        val way = ArrayList<Int>()
        fun go(now: Int): Boolean {
            if (top.all { it == 0 }) return now == 0
            val key = top.toList() + high.toList() + now
            if (key in dead) return false
            // the nearer the middle and the more level, the sooner
            for (p in q.indices) if (top[p] > 0) { val w = puzzle.tons[q[p][top[p] - 1]]
                for (s in (0 until places).sortedBy { kotlin.math.abs(now + w * arm(it)) }) if (high[s] < cfg.high && kotlin.math.abs(now + w * arm(s)) <= cfg.lean) {
                    top[p]--; high[s]++; way.add(p * 100 + s)
                    if (go(now + w * arm(s))) return true
                    top[p]++; high[s]--; way.removeAt(way.lastIndex)
                } }
            dead.add(key)
            return false
        }
        return if (go(pull)) way else null
    }
    fun keep(): Kept? = if (won || lost) null else mapOf("d" to moved, "q" to quay.map { it.joinToString(",") }, "s" to deck.map { it.joinToString(",") }, "o" to order.toList())
    fun resume(j: J) {
        fun read(k: String, to: List<ArrayList<Int>>) { val l = j[k].list; require(l.size == to.size); for ((i, x) in l.withIndex()) { to[i].clear(); val t = x.raw as String; if (t.isNotEmpty()) to[i].addAll(t.split(",").map { it.toInt() }) } }
        read("q", quay); read("s", deck)
        order.clear(); for (x in j["o"].list) order.add(x.int)
        moved = j["d"].int
        require((quay.flatten() + deck.flatten()).sorted() == puzzle.tons.indices.toList() && order.sorted() == deck.flatten().sorted() && deck.all { it.size <= cfg.high } && kotlin.math.abs(pull) <= cfg.lean && !won && left > 0)
    }
    fun good(k: Kept): Boolean = PortGame(puzzle).also { it.resume(J(k)) }.let { g -> (g.rest()?.size ?: 99) <= g.left }
}

object Ports {
    fun make(cfg: PortCfg): PortPuzzle {
        for (attempt in 0 until 2000) return attempt(cfg, Rng(cfg.seed + attempt * 7919)) ?: continue
        error("no port level for seed ${cfg.seed}")
    }
    fun attempt(cfg: PortCfg, rng: Rng): PortPuzzle? {
        val tons = IntArray(cfg.boxes) { 1 + rng.int(cfg.heavy) }
        if (tons.toSet().size < minOf(3, cfg.boxes - 1)) return null
        val piles = List(cfg.piles) { ArrayList<Int>() }
        for (b in tons.indices) piles[if (b < cfg.piles) b else rng.int(cfg.piles)].add(b)
        if (piles.any { it.size > 4 }) return null
        val p = PortPuzzle(cfg, tons, piles, emptyList())
        val way = PortGame(p).rest() ?: return null
        return PortPuzzle(cfg, tons, piles, way)
    }
}
