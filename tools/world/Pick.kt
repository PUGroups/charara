import com.pugroups.charara.logic.*

/**
 * Chooses the seeds of GameBoards.kt: every board is laid at the first try (so a phone opens it at once), and a simple player loses it about as often as wanted.
 *
 *     Pick.kt goods|light|floor|lock|cogs|loom
 */
private fun goods(p: GoodsPuzzle, plays: Int): Int {
    var lost = 0
    val rng = Rng(5)
    repeat(plays) {
        val g = GoodsGame(p)
        while (!g.won && !g.lost) {
            // he puts things to their like, sees three that lie open, and otherwise tries something
            var best = -1; var top = -1e9
            for (to in g.front.indices) if (g.empty(to)) for (from in g.front.indices) if (g.can(from, to)) {
                val k = g.front[from]; val s = to / 3 * 3; val o = from / 3 * 3
                val same = (s..s + 2).count { g.front[it] == k }; val seen = g.front.indices.count { g.front[it] == k && g.shut(it / 3) == 0 }
                val parts = (o..o + 2).count { g.front[it] == k } - 1
                val v = (if (same == 2) 100.0 else if (same == 1 && parts == 0) (if (seen >= 3) 20.0 else 8.0) else if ((s..s + 2).all { g.front[it] < 0 } && parts == 0) 4.0 else 1.0) + rng.next() * 7 - parts * 9
                if (v > top) { top = v; best = from * 64 + to }
            }
            g.move(best / 64, best % 64)
        }
        if (!g.won) lost++
    }
    return lost * 100 / plays
}

private fun light(p: LightPuzzle, plays: Int): Int {
    var lost = 0
    val rng = Rng(5)
    repeat(plays) {
        val g = LightGame(p)
        while (!g.won && !g.lost) {
            // he turns a mirror that the light reaches, rather one that lights something more
            val now = p.lamps.count { g.trace.got[it] == p.color[it] }
            val c = p.turnable.maxByOrNull { c ->
                val w = g.way.copyOf(); w[c] = 1 - w[c]
                val t = LightTrace(p).run(w, false)
                (p.lamps.count { t.got[it] == p.color[it] } - now) * 1.6 + (if (g.trace.lit[c] != 0) 1.0 else 0.0) + rng.next() * 2
            }!!
            g.turn(c)
        }
        if (!g.won) lost++
    }
    return lost * 100 / plays
}

/** He rolls where most is still to be painted, or now and then just anywhere. */
private fun floor(p: FloorPuzzle, plays: Int): Int {
    var lost = 0; val rng = Rng(5)
    repeat(plays) {
        val g = FloorGame(p)
        while (!g.won && !g.lost) {
            val best = if (rng.next() < 0.55) g.rest(4)?.first() else null
            val d = best ?: (0..3).filter { g.way(it).isNotEmpty() }.maxByOrNull { g.way(it).count { c -> !g.done[c] } * 2 + rng.next() * 3 }!!
            g.roll(d)
        }
        if (!g.won) lost++
    }
    return lost * 100 / plays
}
private fun lock(p: LockPuzzle, plays: Int): Int {
    var lost = 0; val rng = Rng(5)
    repeat(plays) { val g = LockGame(p); while (!g.won && !g.lost) { val m = g.next()!!; if (rng.next() < 0.8) g.turn(m.first, m.second) else g.turn(rng.int(g.rings), if (rng.next() < 0.5) 1 else -1) }; if (!g.won) lost++ }
    return lost * 100 / plays
}
/** He builds on from what turns, towards the wheels, and takes a gear back when he is stuck. */
private fun cogs(p: CogPuzzle, plays: Int): Int {
    var lost = 0; val rng = Rng(5)
    repeat(plays) {
        val g = CogGame(p); var idle = 0
        while (!g.won && !g.lost && idle < 60) {
            val can = ArrayList<IntArray>()
            for (i in g.on.indices) if (g.on[i] < 0) for (q in p.pegs.indices) if (g.fits(i, q)) { val me = Cog(p.pegs[q][0], p.pegs[q][1], p.tray[i]); if ((0 until g.count).any { k -> g.spin[k] != 0 && Cogs.meet(me, g.gear(k)!!) == 0 }) can.add(intArrayOf(i, q)) }
            if (can.isEmpty() || rng.next() < 0.12) { idle++; val out = g.on.indices.filter { g.on[it] >= 0 }; if (out.isNotEmpty()) g.put(out[rng.int(out.size)], -1); continue }
            val good = can.filter { p.right[it[0]] == it[1] }
            val m = if (good.isNotEmpty() && rng.next() < 0.45) good[rng.int(good.size)] else can[rng.int(can.size)]
            g.put(m[0], m[1])
        }
        if (!g.won) lost++
    }
    return lost * 100 / plays
}
private fun loom(p: LoomPuzzle, plays: Int): Int {
    var lost = 0; val rng = Rng(5)
    repeat(plays) { val g = LoomGame(p); while (!g.won && !g.lost) { val r = g.rest(); val t = if (rng.next() < 0.68) r[0] else r[rng.int(r.size)]; if (!g.lay(t)) g.lay(r[0]) }; if (!g.won) lost++ }
    return lost * 100 / plays
}

/** Lays board k with this seed and lets the player try it: how often he loses, and a note; null when the seed is of no use. */
private fun trial(game: String, k: Int, seed: Int): Pair<Int, String>? = when (game) {
    "goods" -> GoodsGen.attempt(GoodsCfg.plan(k, seed), Rng(seed))?.let { goods(it, 60) to "${it.solution.size}/${it.moves}" }
    "light" -> LightGen.attempt(LightCfg.plan(k, seed), Rng(seed))?.let { light(it, 100) to "${it.least}/${it.turns} lamps ${it.lamps.size}" }
    "floor" -> Floors.attempt(FloorCfg.plan(k, seed), Rng(seed))?.let { floor(it, 60) to "${it.solution.size}/${it.rolls} cells ${it.cells}" }
    "lock" -> Locks.attempt(LockCfg.plan(k, seed), Rng(seed))?.let { lock(it, 200) to "${it.least}/${it.turns}" }
    "cogs" -> Cogs.attempt(CogCfg.plan(k, seed), Rng(seed))?.let { cogs(it, 100) to "${it.least}/${it.moves} tray ${it.tray.size} pegs ${it.pegs.size}" }
    else -> Loom.attempt(LoomCfg.plan(k, seed), Rng(seed))?.let { loom(it, 200) to "${it.solution.size}/${it.threads}" }
}

fun main(a: Array<String>) {
    val seeds = ArrayList<Int>()
    val game = a[0]
    for (k in 0 until 48) {
        val want = (if (game == "goods") 5 else 8) + k * (if (game == "goods" || game == "light") 75 else 60) / 47
        var best = 0; var miss = 999; var note = ""
        var found = 0; var seed = 1000 + k * 1000
        while (found < (if (game == "goods") 10 else 24) && seed < 2000000) {
            seed += 7
            val r = trial(game, k, seed) ?: continue
            found++
            val d = kotlin.math.abs(r.first - want)
            if (d < miss) { miss = d; best = seed; note = "lost ${r.first} (want $want) ${r.second}" }
        }
        seeds.add(best); println("$k $best $note")
    }
    println(seeds.joinToString(", "))
}
