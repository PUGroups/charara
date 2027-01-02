import com.pugroups.charara.logic.*

/**
 * Chooses the seeds of GameBoards.kt: every board is laid at the first try (so a phone opens it at once), and a simple player loses it about as often as wanted.
 *
 *     Pick.kt goods|light|floor|lock|cogs|loom|tower|pot|port|sand|shade|heap|tilt|bridge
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

/** He sets what fits, rather where much is decided already, and takes some out again when he is stuck. */
private fun tower(p: TowerPuzzle, plays: Int): Int {
    var lost = 0; val rng = Rng(5); val n = p.cfg.n
    repeat(plays) {
        val g = TowerGame(p); var idle = 0
        while (!g.won && !g.lost && idle < 60) {
            val gaps = p.wall.indices.filter { g.tile(it) == null }
            val c = gaps.filter { c -> g.on.indices.any { g.on[it] < 0 && g.can(it, c) } }.maxByOrNull { c -> listOf(c / n * n + (c + 1) % n, c / n * n + (c % n + n - 1) % n, c - n, c + n).count { it < 0 || it >= p.wall.size || g.tile(it) != null } + rng.next() * 0.9 }
            val dead = gaps.any { c2 -> g.on.indices.none { g.on[it] < 0 && g.can(it, c2) } }
            if (c == null || dead && rng.next() < 0.6) { idle++; val out = g.on.indices.filter { g.on[it] >= 0 }; if (out.isNotEmpty()) g.put(out[rng.int(out.size)], -1); continue }
            val t = g.on.indices.filter { g.on[it] < 0 && g.can(it, c) }; g.put(t[rng.int(t.size)], c)
        }
        if (!g.won) lost++
    }
    return lost * 100 / plays
}
private fun pot(p: PotPuzzle, plays: Int): Int {
    var lost = 0; val rng = Rng(5); val n = p.cfg.n; val all = n * p.cfg.rows
    repeat(plays) {
        val g = PotGame(p); var idle = 0
        // a hole that no shard fills shows him that something is wrong
        fun hole(): Boolean { val seen = BooleanArray(all); for (c in 0 until all) { if (g.at(c) >= 0 || seen[c]) continue; var size = 0; val q = ArrayDeque<Int>(); q.add(c); seen[c] = true
            while (q.isNotEmpty()) { val a = q.removeFirst(); size++; for (b in listOf(a - n, a + n, a / n * n + (a + 1) % n, a / n * n + (a % n + n - 1) % n)) if (b in 0 until all && !seen[b] && g.at(b) < 0) { seen[b] = true; q.add(b) } }
            if (size < g.on.indices.filter { g.on[it] < 0 }.minOf { p.shards[it].size }) return true }; return false }
        while (!g.won && !g.lost && idle < 80) {
            val can = g.on.indices.filter { g.on[it] < 0 }.flatMap { i -> (0 until all).filter { g.can(i, it) }.map { i to it } }
            if (can.isEmpty()) { idle++; val out = g.on.indices.filter { g.on[it] >= 0 && !g.pinned[it] }; if (out.isNotEmpty()) g.put(out[rng.int(out.size)], -1); continue }
            var best: Pair<Int, Int>? = null; var top = -1e9
            for (m in can) { val v = g.cells(m.first, m.second)!!.sumOf { a -> listOf(a - n, a + n, a / n * n + (a + 1) % n, a / n * n + (a % n + n - 1) % n).count { it < 0 || it >= all || g.at(it) >= 0 } } / p.shards[m.first].size.toDouble() + p.shards[m.first].size * 0.25 + rng.next() * 1.6; if (v > top) { top = v; best = m } }
            g.put(best!!.first, best.second)
            if (!g.won && rng.next() < 0.5 && hole()) { idle++; g.put(best.first, -1) }
        }
        if (!g.won) lost++
    }
    return lost * 100 / plays
}
private fun port(p: PortPuzzle, plays: Int): Int {
    var lost = 0; val rng = Rng(5)
    repeat(plays) {
        val g = PortGame(p); var idle = 0
        while (!g.won && !g.lost && idle < 50) {
            val can = g.quay.indices.flatMap { q -> g.deck.indices.filter { g.can(q, it) }.map { q to it } }
            if (can.isEmpty()) { idle++; val s = g.deck.indices.filter { g.canBack(it) }; if (s.isNotEmpty()) g.back(s[rng.int(s.size)]); continue }
            val m = if (rng.next() < 0.35) g.rest()?.first()?.let { it / 100 to it % 100 } else null
            val t = m ?: can.minByOrNull { (q, s) -> kotlin.math.abs(g.pull + p.tons[g.quay[q].last()] * g.arm(s)) + rng.next() * p.cfg.heavy }!!
            g.load(t.first, t.second)
        }
        if (!g.won) lost++
    }
    return lost * 100 / plays
}

/** He builds where both walls still want it, one cube after the other. */
private fun shade(p: ShadePuzzle, plays: Int): Int {
    var lost = 0; val rng = Rng(5); val w = p.cfg.w
    repeat(plays) {
        val g = ShadeGame(p); var idle = 0
        while (!g.won && !g.lost && idle < 60) {
            fun want(c: Int) = minOf(p.back[c % w], p.side[c / w])
            val can = g.tall.indices.filter { g.can(it) && g.tall[it] < want(it) }
            if (can.isEmpty()) { idle++; val t = g.tall.indices.filter { g.tall[it] > 0 }; if (t.isEmpty()) break; val c = t[rng.int(t.size)]; while (g.take(c)) { }; continue }
            val c = can.maxByOrNull { c -> (if (p.back[c % w] == p.side[c / w]) 2.0 else 0.0) + (if (g.back(c % w) < p.back[c % w]) 1.0 else 0.0) + (if (g.side(c / w) < p.side[c / w]) 1.0 else 0.0) + (if (g.tall[c] > 0) 3.0 else 0.0) + rng.next() * 3.2 }!!
            while (g.tall[c] < want(c) && g.add(c)) { }
        }
        if (!g.won) lost++
    }
    return lost * 100 / plays
}
/** He takes what makes three with what lies open, and otherwise something that lies on top. */
private fun heap(p: HeapPuzzle, plays: Int): Int {
    var lost = 0; val rng = Rng(5)
    repeat(plays) {
        val g = HeapGame(p)
        while (!g.won && !g.lost) { val open = p.things.indices.filter { g.free(it) }; if (open.isEmpty()) break
            val i = open.maxByOrNull { i -> val k = p.things[i].kind; val n = g.tray.count { p.things[it].kind == k }; val see = open.count { p.things[it].kind == k }; (if (n + see >= 3) 4.0 + n * 2 else n * 1.0) + rng.next() * 5 }!!; g.take(i) }
        if (!g.won) lost++
    }
    return lost * 100 / plays
}

/** Lays board k with this seed and lets the player try it: how often he loses, and a note; null when the seed is of no use. */
private fun trial(game: String, k: Int, seed: Int): Pair<Int, String>? = when (game) {
    "goods" -> GoodsGen.attempt(GoodsCfg.plan(k, seed), Rng(seed))?.let { goods(it, 60) to "${it.solution.size}/${it.moves}" }
    "light" -> LightGen.attempt(LightCfg.plan(k, seed), Rng(seed))?.let { light(it, 100) to "${it.least}/${it.turns} lamps ${it.lamps.size}" }
    "floor" -> Floors.attempt(FloorCfg.plan(k, seed), Rng(seed))?.let { floor(it, 60) to "${it.solution.size}/${it.rolls} cells ${it.cells}" }
    "tower" -> Towers.attempt(TowerCfg.plan(k, seed), Rng(seed))?.let { tower(it, 100) to "${it.gaps}/${it.moves}" }
    "pot" -> Pots.attempt(PotCfg.plan(k, seed), Rng(seed))?.let { pot(it, 60) to "${it.shards.size} shards, ${it.moves} moves" }
    "port" -> Ports.attempt(PortCfg.plan(k, seed), Rng(seed))?.let { port(it, 60) to "${it.tons.toList()} lean ${it.cfg.lean} moves ${it.moves}" }
    // the ways must work; digging straight down must not, except at the start. The winding of the ways tells how hard it is
    "sand" -> Sands.attempt(SandCfg.plan(k, seed), Rng(seed))?.let { p -> if (!Sands.proves(p) || (k > 4 && Sands.proves(p, true))) null else p.way.sumOf { w -> (1 until w.size).count { w[it] % SandGame.W != w[it - 1] % SandGame.W } } to "${p.way.size} ways" }
    "shade" -> Shades.attempt(ShadeCfg.plan(k, seed), Rng(seed))?.let { shade(it, 100) to "${it.cubes}/${it.moves}" }
    "heap" -> Heaps.attempt(HeapCfg.plan(k, seed), Rng(seed))?.let { heap(it, 60) to "${it.things.size} things" }
    // how many holes lie beside the way, and how long it is
    "tilt" -> Tilts.attempt(TiltCfg.plan(k, seed), Rng(seed))?.let { p -> val s = Tilts.drive(p); if (s < 0f) null else p.way.size + p.hole.count { it } to "${p.way.size} cells $s s" }
    "bridge" -> Bridges.attempt(BridgeCfg.plan(k, seed), Rng(seed))?.let { p -> p.solution.size * 3 to "${p.solution.size} beams gap ${p.cfg.gap} load ${p.cfg.load}" }
    "lock" -> Locks.attempt(LockCfg.plan(k, seed), Rng(seed))?.let { lock(it, 200) to "${it.least}/${it.turns}" }
    "cogs" -> Cogs.attempt(CogCfg.plan(k, seed), Rng(seed))?.let { cogs(it, 100) to "${it.least}/${it.moves} tray ${it.tray.size} pegs ${it.pegs.size}" }
    else -> Loom.attempt(LoomCfg.plan(k, seed), Rng(seed))?.let { loom(it, 200) to "${it.solution.size}/${it.threads}" }
}

fun main(a: Array<String>) {
    val seeds = ArrayList<Int>()
    val game = a[0]
    // the second argument: the first board to choose (48 and up: those of the last seven countries)
    val from = a.getOrNull(1)?.toInt() ?: 0
    for (ref in from until (if (from < 48) 48 else 69)) {
        val k = GameBoards.hard(ref)
        val want = if (game == "sand") 6 + k * 34 / 47 else (if (game == "goods") 5 else 8) + k * (if (game == "goods" || game == "light") 75 else 60) / 47
        var best = 0; var miss = 999; var note = ""
        var found = 0; var seed = 1000 + ref * 1000 + (if (ref < 48) 0 else 3000000)
        while (found < (if (game == "goods") 10 else if (game == "sand") 7 else 24) && seed < 5000000) {
            seed += 7
            val r = trial(game, k, seed) ?: continue
            found++
            val d = kotlin.math.abs(r.first - want)
            if (d < miss) { miss = d; best = seed; note = "lost ${r.first} (want $want) ${r.second}" }
        }
        seeds.add(best); println("$ref $best $note")
    }
    println(seeds.joinToString(", "))
}
