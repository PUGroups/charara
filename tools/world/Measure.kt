import com.pugroups.charara.logic.*
import java.io.File
import java.util.concurrent.Callable
import java.util.concurrent.Executors
import kotlin.math.abs

/**
 * Plays every level of the campaign with simple players and writes how hard its board is.
 *
 *     Measure.kt boards KINDS measured.json          kind and board -> a number that only means something within its kind
 *     Measure.kt moves goals.txt match-moves.json     match boards -> the moves with which the simple player loses as often as wanted
 *
 * Compile with the logic module, its tests (for Bots) and run from the repository root. order.py uses what this writes.
 */
private val pool = Executors.newFixedThreadPool(2) { r -> Thread(r).also { it.isDaemon = true } }

private fun bus(p: BusPuzzle, plays: Int): Int {
    var lost = 0
    val rng = Rng(79)
    repeat(plays) {
        val g = BusGame(p)
        while (true) {
            while (g.board() != null) { }
            if (g.won) break
            val open = p.buses.filter { g.isOnLot(it.id) && g.clear(it.id) }
            if (g.lost || open.isEmpty()) { lost++; break }
            val first = g.waiting(1)[0]
            val b = if (rng.next() < 0.1) open[rng.int(open.size)] else open.maxByOrNull { (if (it.color == first) 3.0 else if (it.color in g.waiting(8)) 1.0 else 0.0) + rng.next() }!!
            if (g.tap(b.id) < 0) { lost++; break }
        }
    }
    return lost * 100 / plays
}

private fun hard(d: GameData, t: LevelType, r: Int): Double = when (t) {
    LevelType.BUS -> bus(BusGen.make(BusCfg.of(r)), 300).toDouble()
    LevelType.BANDS -> Bots.tray(BandGen.make(BandCfg.of(r)).tray, 300).toDouble()
    LevelType.TILES -> Bots.tray(TileGen.make(TileCfg.of(r)).tray, 300).toDouble()
    LevelType.WOOL -> Bots.wool(WoolGen.make(WoolCfg.of(r)), 300).toDouble()
    LevelType.CUBES -> CubeGen.make(CubeCfg.of(r)).cubes.size.toDouble()
    LevelType.PATH -> PathMaze(PathCfg.of(r)).solution.size.toDouble()
    LevelType.ROPES -> RopeGen.make(RopeCfg.of(r)).let { it.solution.size + it.twists.size * 0.5 }
    LevelType.RINGS -> RingGen.make(RingCfg.of(r)).let { it.solution.size + it.rings.size * 0.5 }
    LevelType.PLANKS -> PlankGen.make(PlankCfg.of(r)).let { it.solution.size + it.planks.size * 2.0 }
    LevelType.WATER, LevelType.NUTS -> (if (t == LevelType.WATER) d.puzzles.water else d.puzzles.nuts)[r].let { c ->
        (StackSolver.solve(StackGen.make(c.colors, c.cap, c.empties, t == LevelType.NUTS, c.seed, c.scramble), 200000) ?: error("no way")).size.toDouble()
    }
    LevelType.RECTS -> d.puzzles.rects[r].let { c -> c.w * c.h * 0.25 + ShikakuGen.make(c.w, c.h, c.seed, c.maxArea).reference.size }
    LevelType.ARROWS -> d.puzzles.arrows[r].let { c -> ArrowGen.make(c.w, c.h, c.seed, c.fill, c.minLen, c.maxLen).let { it.arrows.size + 12.0 * (1 - it.freeIds().size.toDouble() / it.arrows.size) } }
    LevelType.BLOCKS -> d.puzzles.blocks[r].let { it.target + it.prefill * 30.0 }
    else -> 0.0
}

private fun losses(cfg: MatchCfg, plays: Int): Int {
    var lost = 0
    repeat(plays) { n ->
        val s = Match.create(cfg.withSeed(1000 + n * 37))
        var guard = 0
        while (s.over.isNullOrEmpty() && guard++ < 200) { val q = Match.hint(s) ?: break; Match.swap(s, q.first, q.second) }
        if (s.over != "win") lost++
    }
    return lost * 100 / plays
}

/** Few steps away from the moves it has: the losses fall as the moves grow. */
private fun moves(cfg: MatchCfg, want: Int): Pair<Int, Int> {
    val tried = HashMap<Int, Int>()
    fun at(m: Int) = tried.getOrPut(m) { losses(cfg.withMoves(m), 60) }
    var m = cfg.moves
    if (abs(at(m) - want) <= 5) return m to at(m)
    var lo = maxOf(8, m / 2); var hi = m * 2
    while (lo <= hi) { m = (lo + hi) / 2; if (at(m) > want) lo = m + 1 else hi = m - 1 }
    return tried.entries.sortedWith(compareBy({ abs(it.value - want) }, { -it.key })).first().toPair()
}

private fun MatchCfg.withMoves(m: Int) = MatchCfg(name, w, h, kinds, m, seed, mask, jelly, goals)

fun main(a: Array<String>) {
    val d = GameData.load { File("assets/data/$it.json").readText() }
    if (a[0] == "moves") {
        val jobs = File(a[1]).readLines().map { l -> l.split(" ").map { it.toInt() } }.map { (r, want) -> r to pool.submit(Callable { moves(d.match[r], want).also { println("$r ${d.match[r].name} ${d.match[r].moves} -> ${it.first}, lost ${it.second}, wanted $want") } }) }
        File(a[2]).writeText(jobs.joinToString(",", "{", "}\n") { (r, f) -> "\"$r\":${f.get().first}" })
        return
    }
    val jobs = d.levels.filter { it.type.key in a[1].split(",") }.groupBy { it.type }.mapValues { (t, l) -> l.map { it.ref }.sorted().map { r -> r to pool.submit(Callable { hard(d, t, r) }) } }
    File(a[2]).writeText(jobs.entries.joinToString(",\n", "{\n", "\n}\n") { (t, l) -> "\"${t.key}\":" + l.joinToString(",", "{", "}") { (r, f) -> "\"$r\":${f.get()}" } })
}
