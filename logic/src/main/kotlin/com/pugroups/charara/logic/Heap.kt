package com.pugroups.charara.logic

/** The size of a treasure level: `threes` sets of three things of `kinds` kinds in a chest, `mix` how many kinds are open at a time in the known way, and the places of the tray. */
class HeapCfg(val kinds: Int, val threes: Int, val mix: Int, val tray: Int, val seed: Int) {
    companion object {
        /** How many more places can be bought. */
        const val MORE = 2
        val COUNT = GameBoards.HEAP.size
        fun of(ref: Int): HeapCfg { val r = ref.coerceIn(0, COUNT - 1); return plan(GameBoards.hard(r), GameBoards.HEAP[r]) }

        /** `k` is how hard, 0 to 47. */
        fun plan(k: Int, seed: Int): HeapCfg = HeapCfg(minOf(14, 4 + k * 11 / 47), 5 + k * 19 / 47, if (k < 6) 1 else if (k < 20) 2 else 3, if (k < 30) 6 else 5, seed)
    }
}

/** A thing in the chest: its kind, where its middle lies, how high, and how it is turned. */
class Thing3(val kind: Int, val x: Float, val y: Float, val z: Float, val a: Float, val b: Float)
class HeapPuzzle(val cfg: HeapCfg, val things: List<Thing3>, val solution: List<Int>) {
    /** `over[i]`: the things that lie on thing i. */
    val over = things.indices.map { i -> things.indices.filter { Heaps.covers(things[it], things[i]) } }
}

/** A thing on which nothing lies goes to the tray; three alike vanish from it. The level is lost when the tray is full. */
class HeapGame(val puzzle: HeapPuzzle) {
    val gone = BooleanArray(puzzle.things.size)
    /** What lies in the tray, like beside like. */
    val tray = ArrayList<Int>()
    var places = puzzle.cfg.tray
        private set
    var taken = 0
        private set
    val left get() = gone.count { !it }
    val won get() = left == 0 && tray.isEmpty()
    val full get() = tray.size >= places
    val lost get() = !won && full
    val extra get() = places - puzzle.cfg.tray
    fun free(i: Int) = !gone[i] && puzzle.over[i].all { gone[it] }
    fun addPlace() { places++ }

    /** Takes thing i. Returns the things that made three alike (empty: none). */
    fun take(i: Int): List<Int> {
        if (!free(i) || full) return emptyList()
        gone[i] = true; taken++
        val k = puzzle.things[i].kind
        val at = tray.indexOfLast { puzzle.things[it].kind == k }
        if (at < 0) tray.add(i) else tray.add(at + 1, i)
        val same = tray.filter { puzzle.things[it].kind == k }
        if (same.size < 3) return emptyList()
        tray.removeAll(same.toSet())
        return same
    }
    /** How many of at most `most` more places are enough to win from here; 0 when none are. */
    fun rescue(most: Int): Int = (1..most).firstOrNull { e -> copy().also { it.places += e }.way() != null } ?: 0
    fun copy(): HeapGame = HeapGame(puzzle).also { gone.copyInto(it.gone); it.tray.addAll(tray); it.places = places; it.taken = taken }

    /** What to take from here on, or null: a search that goes for what completes three first. */
    fun way(tries: Int = 60): List<Int>? {
        val rng = Rng(11)
        for (t in 0 until tries) {
            val g = copy(); val out = ArrayList<Int>()
            while (!g.won && !g.lost) {
                val open = gone.indices.filter { g.free(it) }
                if (open.isEmpty()) break
                val n = IntArray(20); for (i in g.tray) n[puzzle.things[i].kind]++
                val see = IntArray(20); for (i in open) see[puzzle.things[i].kind]++
                val i = open.maxByOrNull { val k = puzzle.things[it].kind; (if (n[k] + see[k] >= 3) 50.0 + n[k] * 20 else n[k] * 6.0) + puzzle.things.indices.count { o -> it in puzzle.over[o] && !g.gone[o] } + rng.next() * (if (t == 0) 0.1 else 12.0) }!!
                g.take(i); out.add(i)
            }
            if (g.won) return out
        }
        // the way in which the chest was filled, as long as the player is still on it
        return if (puzzle.solution.take(taken).all { gone[it] }) puzzle.solution.drop(taken) else null
    }
    fun keep(): Kept? = if (won || lost || extra > 0) null else mapOf("d" to taken, "g" to Keep.bits(gone), "t" to tray.toList())
    fun resume(j: J) { Keep.bits(j["g"], gone); tray.clear(); for (x in j["t"].list) tray.add(x.int); taken = j["d"].int
        require(taken == gone.count { it } && tray.all { gone[it] } && tray.groupBy { puzzle.things[it].kind }.values.all { it.size < 3 } && !won && !lost) }
    fun good(k: Kept): Boolean = HeapGame(puzzle).also { it.resume(J(k)) }.way() != null
}

object Heaps {
    /** The inside of the chest. */
    const val W = 5.6f
    const val D = 6.6f
    private const val R = 0.62f

    fun covers(a: Thing3, b: Thing3): Boolean = a !== b && a.z > b.z + 0.2f && (a.x - b.x) * (a.x - b.x) + (a.y - b.y) * (a.y - b.y) < 0.72f * 0.72f

    fun make(cfg: HeapCfg): HeapPuzzle {
        for (attempt in 0 until 400) return attempt(cfg, Rng(cfg.seed + attempt * 7919)) ?: continue
        error("no treasure level for seed ${cfg.seed}")
    }

    /** The things fall into the chest one by one, each rests on those below; then they are taken out again, and on the way out they get their kinds. */
    fun attempt(cfg: HeapCfg, rng: Rng): HeapPuzzle? {
        val n = cfg.threes * 3
        class P(val x: Float, val y: Float, val z: Float, val a: Float, val b: Float)
        val all = ArrayList<P>()
        for (i in 0 until n) {
            var best: P? = null
            // it rolls to the lowest of a few places
            for (t in 0 until 5) { val x = R + rng.next().toFloat() * (W - 2 * R); val y = R + rng.next().toFloat() * (D - 2 * R); var z = 0f
                for (o in all) { val q = (o.x - x) * (o.x - x) + (o.y - y) * (o.y - y); if (q < 1.0f) z = maxOf(z, o.z + kotlin.math.sqrt(1.0f - q) * 0.78f) }
                if (best == null || z < best.z) best = P(x, y, z, rng.next().toFloat() * 360f, rng.next().toFloat()) }
            all.add(best!!)
        }
        val blank = HeapPuzzle(cfg, all.map { Thing3(0, it.x, it.y, it.z, it.a, it.b) }, emptyList())
        val gone = BooleanArray(n); val order = ArrayList<Int>(); val kind = IntArray(n)
        val kinds = rng.shuffle((0 until cfg.threes).map { it % cfg.kinds }.toMutableList())
        // some kinds are open at a time; each pick goes to one of them
        val open = ArrayList<IntArray>(); var next = 0
        while (order.size < n) {
            while (open.size < cfg.mix && next < kinds.size) { val k = kinds[next]; if (open.any { it[0] == k }) { val o = (next + 1 until kinds.size).firstOrNull { q -> open.none { it[0] == kinds[q] } } ?: break; kinds[next] = kinds[o]; kinds[o] = k }; open.add(intArrayOf(kinds[next++], 0)) }
            val o = open[rng.int(open.size)]
            val free = (0 until n).filter { i -> !gone[i] && blank.over[i].all { gone[it] } }
            if (free.isEmpty()) return null
            val i = free[rng.int(free.size)]
            gone[i] = true; order.add(i); kind[i] = o[0]
            if (++o[1] == 3) open.remove(o)
        }
        val p = HeapPuzzle(cfg, all.mapIndexed { i, q -> Thing3(kind[i], q.x, q.y, q.z, q.a, q.b) }, order)
        val g = HeapGame(p)
        for (i in order) { if (g.lost) return null; g.take(i) }
        return if (g.won) p else null
    }
}
