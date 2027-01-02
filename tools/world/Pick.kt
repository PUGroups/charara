import com.pugroups.charara.logic.*

/**
 * Chooses the seeds of GameBoards.kt: every board is laid at the first try (so a phone opens it at once), and a simple player loses it about as often as wanted.
 *
 *     Pick.kt goods|light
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

fun main(a: Array<String>) {
    val seeds = ArrayList<Int>(); val shown = ArrayList<String>()
    for (k in 0 until 48) {
        val want = if (a[0] == "goods") 5 + k * 75 / 47 else 10 + k * 75 / 47
        var best = 0; var miss = 999; var note = ""
        var found = 0; var seed = 1000 + k * 1000
        while (found < (if (a[0] == "goods") 10 else 24) && seed < 1000000) {
            seed += 7
            val lost = if (a[0] == "goods") GoodsGen.attempt(GoodsCfg.plan(k, seed), Rng(seed))?.let { goods(it, 60) to "${it.solution.size}/${it.moves}" }
                else LightGen.attempt(LightCfg.plan(k, seed), Rng(seed))?.let { light(it, 100) to "${it.least}/${it.turns} lamps ${it.lamps.size}" }
            if (lost == null) continue
            found++
            val d = kotlin.math.abs(lost.first - want)
            if (d < miss) { miss = d; best = seed; note = "lost ${lost.first} (want $want) way ${lost.second}" }
        }
        seeds.add(best); println("$k $best $note")
    }
    println(seeds.joinToString(", "))
}
