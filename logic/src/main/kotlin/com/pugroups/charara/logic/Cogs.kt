package com.pugroups.charara.logic

/** The size of a gear level: the board in units, `chain` gears to be put in, `ends` wheels to be driven, `more` gears and `pegs` that are of no use, whether the wheels want a direction, and spare moves. */
class CogCfg(val w: Int, val h: Int, val chain: Int, val ends: Int, val more: Int, val pegs: Int, val turning: Boolean, val spare: Int, val seed: Int) {
    companion object {
        val COUNT = GameBoards.COGS.size
        fun of(ref: Int): CogCfg { val r = ref.coerceIn(0, COUNT - 1); return plan(GameBoards.hard(r), GameBoards.COGS[r]) }

        /** `k` is how hard, 0 to 47. */
        fun plan(k: Int, seed: Int): CogCfg = CogCfg(if (k < 6) 10 else if (k < 20) 12 else 14, if (k < 6) 10 else if (k < 20) 13 else 15,
            if (k < 2) 2 else if (k < 8) 3 else if (k < 20) 4 else if (k < 34) 5 else 6, if (k < 10) 1 else if (k < 34) 2 else 3, if (k < 4) 0 else if (k < 24) 1 else 2,
            1 + k / 5, k >= 14, if (k < 8) 6 else if (k < 20) 5 else if (k < 36) 4 else 3, seed)
    }
}

/** A gear of radius `r` (1, 2 or 3 units) whose middle is at (x, y). */
class Cog(val x: Int, val y: Int, val r: Int)

/** `motor` turns to the right; `ends` must turn (`want[i]`: 1 to the right, -1 to the left, 0 either way). `tray` are the gears to put in, `right[i]` the peg where gear i belongs (-1: none). */
class CogPuzzle(val cfg: CogCfg, val motor: Cog, val ends: List<Cog>, val want: IntArray, val pegs: List<IntArray>, val tray: IntArray, val right: IntArray) {
    val least = right.count { it >= 0 }
    val moves = least + cfg.spare
}

/** Two gears mesh when the distance of their middles is exactly the sum of their radii. */
class CogGame(val puzzle: CogPuzzle) {
    /** On which peg each gear of the tray sits (-1: it lies in the tray). */
    val on = IntArray(puzzle.tray.size) { -1 }
    val pinned = BooleanArray(puzzle.tray.size)
    var moved = 0
        private set
    val left get() = puzzle.moves - moved
    private val fixed = listOf(puzzle.motor) + puzzle.ends
    /** All gears: the motor, the ends, and then those of the tray (null while in the tray). */
    fun gear(i: Int): Cog? = if (i < fixed.size) fixed[i] else on[i - fixed.size].let { p -> if (p < 0) null else Cog(puzzle.pegs[p][0], puzzle.pegs[p][1], puzzle.tray[i - fixed.size]) }
    val count get() = fixed.size + on.size
    val first get() = fixed.size
    /** How each gear turns: 1 to the right, -1 to the left, 0 it stands still. `from`: the gear that drives it. */
    val spin = IntArray(fixed.size + on.size)
    val from = IntArray(spin.size) { -1 }
    var jammed = false
        private set
    val won get() = !jammed && puzzle.ends.indices.all { spin[it + 1] != 0 && (puzzle.want[it] == 0 || spin[it + 1] == puzzle.want[it]) }
    val lost get() = !won && left <= 0
    init { run() }

    private fun run() {
        spin.fill(0); from.fill(-1); jammed = false
        val g = Array(count) { gear(it) }
        spin[0] = 1
        val q = ArrayDeque<Int>(); q.add(0)
        while (q.isNotEmpty()) {
            val a = q.removeFirst()
            for (b in g.indices) {
                if (b == a || g[b] == null || Cogs.meet(g[a]!!, g[b]!!) != 0) continue
                if (spin[b] == 0) { spin[b] = -spin[a]; from[b] = a; q.add(b) } else if (spin[b] == spin[a]) jammed = true
            }
        }
    }
    /** Can gear `i` of the tray sit on peg `p`? Not where another one is or reaches. */
    fun fits(i: Int, p: Int): Boolean {
        if (pinned[i] || on[i] == p) return false
        val me = Cog(puzzle.pegs[p][0], puzzle.pegs[p][1], puzzle.tray[i])
        for (k in 0 until count) { if (k == first + i) continue; val o = gear(k) ?: continue; if (Cogs.meet(me, o) < 0) return false }
        return true
    }
    /** Putting a gear on a peg is a move; putting it back is free. */
    fun put(i: Int, p: Int): Boolean {
        if (won || left <= 0 || pinned[i] || (p >= 0 && !fits(i, p)) || on[i] == p) return false
        on[i] = p
        if (p >= 0) moved++
        run()
        return true
    }
    /** Puts one more gear where it belongs, takes away what is in its way, and fixes it. Costs no move. Returns the gear, or -1. */
    fun help(): Int {
        val i = on.indices.firstOrNull { puzzle.right[it] >= 0 && !pinned[it] && on[it] != puzzle.right[it] } ?: on.indices.firstOrNull { on[it] >= 0 && puzzle.right[it] < 0 } ?: return -1
        if (puzzle.right[i] < 0) { on[i] = -1; run(); return i }
        val p = puzzle.pegs[puzzle.right[i]]; val me = Cog(p[0], p[1], puzzle.tray[i])
        for (k in on.indices) if (k != i && on[k] >= 0) { val o = gear(first + k)!!; val m = Cogs.meet(me, o); if (m < 0 || (o.x == me.x && o.y == me.y) || puzzle.right[k] != on[k]) on[k] = -1 }
        on[i] = puzzle.right[i]; pinned[i] = true
        run()
        return i
    }
    fun keep(): Kept? = if (won || lost) null else mapOf("o" to on.toList(), "d" to moved, "p" to Keep.bits(pinned))
    fun resume(j: J) { Keep.ints(j["o"], on); Keep.bits(j["p"], pinned); moved = j["d"].int; require(on.all { it in -1 until puzzle.pegs.size }); run(); require(!won && left > 0) }
    /** Enough moves are left to put every gear where it belongs. */
    fun good(k: Kept): Boolean = CogGame(puzzle).also { it.resume(J(k)) }.let { g -> g.on.indices.count { puzzle.right[it] >= 0 && g.on[it] != puzzle.right[it] } <= g.left }
}

object Cogs {
    /** 0: they mesh, more: they are apart, less: they would overlap. */
    fun meet(a: Cog, b: Cog): Int { val dx = a.x - b.x; val dy = a.y - b.y; val s = a.r + b.r; return (dx * dx + dy * dy).compareTo(s * s) }
    private val WAYS = listOf(1 to 0, 0 to 1, -1 to 0, 0 to -1)
    private val SLANT = listOf(3 to 4, 4 to 3, -3 to 4, -4 to 3, 3 to -4, 4 to -3, -3 to -4, -4 to -3)

    fun make(cfg: CogCfg): CogPuzzle {
        for (attempt in 0 until 20000) return attempt(cfg, Rng(cfg.seed + attempt * 7919)) ?: continue
        error("no gear level for seed ${cfg.seed}")
    }

    fun attempt(cfg: CogCfg, rng: Rng): CogPuzzle? {
        fun inside(g: Cog) = g.x - g.r >= 0 && g.y - g.r >= 0 && g.x + g.r <= cfg.w && g.y + g.r <= cfg.h
        val all = ArrayList<Cog>(); val spin = ArrayList<Int>(); val kids = ArrayList<Int>()
        all.add(Cog(2 + rng.int(cfg.w - 3), cfg.h - 2 - rng.int(2), 2).also { if (!inside(it)) return null }); spin.add(1); kids.add(0)
        fun grow(from: Int, r: Int): Boolean {
            val a = all[from]; val s = a.r + r
            val to = rng.shuffle((WAYS.map { (x, y) -> Cog(a.x + x * s, a.y + y * s, r) } + (if (s == 5) SLANT.map { (x, y) -> Cog(a.x + x, a.y + y, r) } else emptyList())).toMutableList())
            val g = to.firstOrNull { g -> inside(g) && all.indices.all { it == from || meet(g, all[it]) > 0 } } ?: return false
            all.add(g); spin.add(-spin[from]); kids.add(0); kids[from]++
            return true
        }
        // the train that is to be found again
        for (i in 0 until cfg.chain) if (!grow(if (i == 0 || rng.next() < 0.72) all.lastIndex else rng.int(all.size), 1 + rng.int(3))) return null
        // wheels where the train ends
        val tips = (1..cfg.chain).filter { kids[it] == 0 }.toMutableList()
        if (tips.size > cfg.ends) return null
        while (tips.size < cfg.ends) tips.add(1 + rng.int(cfg.chain))
        for (t in tips) if (!grow(t, 2)) return null
        // the wheels are not to be driven by the motor itself
        val chain = all.subList(1, cfg.chain + 1).toList()
        val ends = all.subList(cfg.chain + 1, all.size).toList()
        if (ends.minOf { kotlin.math.abs(it.y - all[0].y) + kotlin.math.abs(it.x - all[0].x) } < 6) return null
        val pegs = ArrayList<IntArray>()
        for (g in chain) pegs.add(intArrayOf(g.x, g.y))
        val still = listOf(all[0]) + ends
        var tries = 0
        while (pegs.size < cfg.chain + cfg.pegs) {
            if (tries++ > 300) return null
            val x = 1 + rng.int(cfg.w - 1); val y = 1 + rng.int(cfg.h - 1)
            if (pegs.any { (it[0] - x) * (it[0] - x) + (it[1] - y) * (it[1] - y) < 3 } || still.any { meet(Cog(x, y, 1), it) < 0 }) continue
            pegs.add(intArrayOf(x, y))
        }
        val spots = rng.shuffle(pegs.indices.toMutableList())
        val where = IntArray(pegs.size); for ((i, s) in spots.withIndex()) where[s] = i
        val loose = rng.shuffle((chain.mapIndexed { i, g -> g.r to where[i] } + List(cfg.more) { (1 + rng.int(3)) to -1 }).toMutableList())
        return CogPuzzle(cfg, all[0], ends, IntArray(ends.size) { if (cfg.turning) spin[cfg.chain + 1 + it] else 0 }, spots.map { pegs[it] }, IntArray(loose.size) { loose[it].first }, IntArray(loose.size) { loose[it].second })
    }
}
