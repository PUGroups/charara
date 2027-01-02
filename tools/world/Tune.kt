import com.pugroups.charara.logic.*
import java.io.File
import java.util.concurrent.Callable
import java.util.concurrent.Executors
import kotlin.math.abs

/**
 * Chooses the boards of the long journey: for every level of plan.txt it plays many deals with simple players and takes the one
 * that is as hard as the plan asks. Writes tuned.json (for make-world.py) and MoreBoards.kt.
 */
private val pool = Executors.newFixedThreadPool(2) { r -> Thread(r).also { it.isDaemon = true } }
private fun <T> each(n: Int, f: (Int) -> T): List<T> = pool.invokeAll((0 until n).map { i -> Callable { f(i) } }).map { it.get() }

private fun target(t: Int, top: Int) = if (t < 2) 0 else top * (t - 1) / 20

private object Players {
    fun tray(p: TrayPuzzle, plays: Int): Int {
        var lost = 0
        val rng = Rng(77)
        repeat(plays) {
            val g = TrayGame(p)
            while (!g.won && !g.lost) {
                val open = (0 until g.n).filter { g.free(it) }
                val tray = g.tray.groupingBy { g.kinds[it] }.eachCount()
                val near = open.groupingBy { g.kinds[it] }.eachCount()
                g.take(if (rng.next() < 0.1) open[rng.int(open.size)] else open.maxByOrNull { i ->
                    val have = tray[g.kinds[i]] ?: 0
                    have * 2.0 + (if (have + near[g.kinds[i]]!! >= 3) 3.0 else 0.0) + rng.next()
                }!!)
            }
            if (g.lost) lost++
        }
        return lost * 100 / plays
    }
    fun wool(p: WoolPuzzle, plays: Int): Int {
        var lost = 0
        val rng = Rng(78)
        repeat(plays) {
            val g = WoolGame(p)
            while (!g.won && !g.lost) {
                val open = p.layers.indices.filter { g.color(it) >= 0 && (g.waiting.size < g.pegs || g.boxFor(g.color(it)) >= 0) }
                g.tap(if (rng.next() < 0.1) open[rng.int(open.size)] else open.maxByOrNull { (if (g.boxFor(g.color(it)) >= 0) 2.0 else 0.0) + rng.next() }!!)
            }
            if (g.lost) lost++
        }
        return lost * 100 / plays
    }
    fun bus(p: BusPuzzle, plays: Int): Int {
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
}

/** The seed whose board comes nearest to the rate that is wanted. */
private fun pick(i: Int, t: Int, want: Int, tries: Int, rate: (Int, Int) -> Int?): Int {
    val c = (1..tries).mapNotNull { s -> val seed = 20000 + i * 1009 + s * 13; try { rate(seed, 30)?.let { seed to abs(it - want) } } catch (e: IllegalStateException) { null } }
    return c.sortedBy { it.second }.take(4).minByOrNull { abs((rate(it.first, 120) ?: 999) - want) }?.first ?: error("no board for $i tier $t")
}

private fun quick(limit: Int, f: () -> Unit): Boolean { val a = System.nanoTime(); f(); return (System.nanoTime() - a) / 1000000 <= limit }

private val DOME = listOf("###..###", "##....##", "#......#", "........", "........", "........", "........", "........", "........")
private val BOAT = listOf(".........", ".........", ".........", ".........", ".........", "#.......#", "##.....##")
private val CROSS = listOf("##....##", "##....##", "........", "........", "........", "........", "##....##", "##....##")
private val DIAMOND = listOf("###...###", "##.....##", "#.......#", ".........", ".........", ".........", "#.......#", "##.....##", "###...###")
private val ARCH = listOf("........", "........", "........", "........", "........", "........", "...##...", "...##...")
private val CORNERS = listOf("#......#", "........", "........", "........", "........", "........", "........", "#......#")
private val STEPS = listOf("####....", "###.....", "##......", "........", "........", "........", "........", "........")
private val PLAIN8 = List(8) { "........" }
private val PLAIN9 = List(9) { "........" }
private val MASKS = listOf(PLAIN8, DOME, BOAT, CROSS, PLAIN9, DIAMOND, ARCH, CORNERS, STEPS)

private fun json(s: List<String>) = s.joinToString(",", "[", "]") { "\"$it\"" }

private fun match(i: Int, t: Int): String = (0..4).firstNotNullOfOrNull { match(i, t, (i + it) % 5) } ?: error("match $i")

private fun match(i: Int, t: Int, style: Int): String? {
    val rng = Rng(31000 + i * 77)
    val mask = MASKS[(i * 4 + i / 9) % MASKS.size]
    val w = mask[0].length; val h = mask.size
    val kinds = if (t < 6) 5 else 6
    val jelly = if (style != 1 && style != 3) emptyList() else List(h) { r -> String(CharArray(w) { c ->
        if (mask[r][c] == '#') '.' else {
            val u = abs(r - (h - 1) / 2.0); val v = abs(c - (w - 1) / 2.0)
            val on = when (i / 5 % 4) { 0 -> u + v < 3.2; 1 -> maxOf(u, v) > 2.4; 2 -> (r + c) % 2 == 0 && u < 3 && v < 3; else -> abs(u - v) < 0.9 }
            if (!on) '.' else if (t > 9 && u + v < 1.6) '2' else '1'
        } }) }
    val a = rng.int(kinds); val b = (a + 1 + rng.int(kinds - 1)) % kinds
    val n = 13 + t / 4
    val goals = when (style) {
        0 -> listOf(Goal("color", a, n + 2), Goal("color", b, n))
        1 -> listOf(Goal("jelly", 0, 0), Goal("color", a, n))
        2 -> listOf(Goal("score", 0, 2000 + t * 70), Goal("drop", 0, if (t < 8) 1 else 2))
        3 -> listOf(Goal("jelly", 0, 0), Goal("score", 0, 1900 + t * 70))
        else -> listOf(Goal("color", a, n + 1), Goal("drop", 0, if (t < 10) 1 else 2))
    }
    // a simple player should win 85 of 100 at the start of the journey, 45 at its end
    val want = 85 - t * 40 / 21
    var best = 0; var off = 999
    for (seed in listOf(3000 + i * 7, 3003 + i * 7)) {
        var lo = 14; var hi = 46
        while (lo <= hi) {
            val moves = (lo + hi) / 2
            val cfg = MatchCfg("x", w, h, kinds, moves, seed, if (mask.all { '#' !in it }) emptyList() else mask, jelly, goals)
            check(Match.validate(cfg).isEmpty()) { Match.validate(cfg) }
            var wins = 0
            repeat(26) { n ->
                val s = Match.create(cfg.withSeed(1000 + n * 37 + i))
                var guard = 0
                while (s.over.isNullOrEmpty() && guard++ < 200) { val q = Match.hint(s) ?: break; Match.swap(s, q.first, q.second) }
                if (s.over == "win") wins++
            }
            val rate = wins * 100 / 26
            if (abs(rate - want) < off && rate >= 38) { off = abs(rate - want); best = moves * 100000 + seed }
            if (rate > want) hi = moves - 1 else lo = moves + 1
        }
        if (off <= 8) break
    }
    if (best == 0) return null
    val g = goals.joinToString(",") { "{\"t\":\"${it.t}\"" + (if (it.t == "color") ",\"k\":${it.k}" else "") + (if (it.t != "jelly") ",\"n\":${it.n}" else "") + "}" }
    return "{\"w\":$w,\"h\":$h,\"kinds\":$kinds,\"moves\":${best / 100000},\"seed\":${best % 100000}," +
        (if (mask.any { '#' in it }) "\"mask\":${json(mask)}," else "") + (if (jelly.isNotEmpty()) "\"jelly\":${json(jelly)}," else "") + "\"goals\":[$g]}"
}

private fun stack(i: Int, t: Int, single: Boolean): String {
    // tall tubes of ten now and then, else more and more colours
    val tall = t >= 7 && i % 3 == 2
    val cap = if (tall) 10 else 4
    val colors = if (tall) minOf(5, 3 + t / 8) else minOf(10, 5 + t / 4)
    var best = -1; var most = -1
    for (s in 0 until 14) {
        val seed = 40000 + i * 41 + s * 7 + (if (single) 20000 else 0)
        val st = StackGen.make(colors, cap, 2, single, seed)
        if (st.solved) continue
        var path: Int? = null
        if (!quick(900) { path = StackSolver.solve(st, 60000)?.size }) continue
        val p = path ?: continue
        if (p > most) { most = p; best = seed }
    }
    check(best >= 0) { "stack $i tier $t" }
    return "{\"colors\":$colors,\"cap\":$cap,\"empties\":2,\"seed\":$best}"
}

private fun rects(i: Int, t: Int): String {
    val (w, h) = listOf(6 to 6, 6 to 7, 7 to 7, 7 to 8, 8 to 8, 8 to 9, 9 to 9)[minOf(6, t / 3)]
    val area = if (t < 4) 8 else if (t < 9) 10 else 12
    for (s in 0 until 60) {
        val seed = 60000 + i * 61 + s
        val k = ShikakuGen.make(w, h, seed, area)
        if (k.reference.size < 6) continue
        var one = false
        if (quick(1500) { one = ShikakuGen.countSolutions(w, h, k.clue) == 1 } && one) return "{\"w\":$w,\"h\":$h,\"seed\":$seed,\"maxArea\":$area}"
    }
    return "{\"w\":$w,\"h\":$h,\"seed\":${60000 + i * 61},\"maxArea\":$area}"
}

private fun arrows(i: Int, t: Int): String {
    val w = 7 + t * 4 / 21; val h = 9 + t * 7 / 21
    return "{\"w\":$w,\"h\":$h,\"seed\":${70000 + i * 53},\"fill\":${"%.2f".format(java.util.Locale.ROOT, 0.67 + t * 0.004)},\"minLen\":2,\"maxLen\":${7 + t / 4}}"
}

private fun blocks(i: Int, t: Int): String {
    val pre = 4 + t / 2; var goal = 450 + t * 72
    fun play(g0: Int, seed: Int): BlocksGame { val g = BlocksGame(g0, seed, pre); var n = 0; while (!g.won && !g.over && n++ < 600) { val h = g.hint() ?: break; g.place(h.slot, h.r, h.c) }; return g }
    for (s in 0 until 30) {
        val seed = 80000 + i * 97 + s * 11
        if ((0 until 20).count { play(goal, seed + it * 7).won } < 17) { if (s % 6 == 5) goal -= 100; continue }
        val used = (0 until 15).map { play(goal, seed + it * 3) }.filter { it.won }.map { it.placements }.sorted()
        return "{\"target\":$goal,\"seed\":$seed,\"prefill\":$pre,\"par\":${used[used.size / 2] * 11 / 10}}"
    }
    error("blocks $i")
}

fun main(a: Array<String>) {
    val plan = File(a[0]).readLines().filter { it.isNotBlank() }.associate { l -> l.split(" ").let { it[0] to it.drop(1).map { x -> x.toInt() } } }
    val only = a.getOrNull(3)?.split(",")
    // boards that come later start at another number, so that none is dealt twice
    val off = a.getOrNull(4)?.toInt() ?: 0
    val out = File(a[1])
    // a second run may do some kinds only: the others stay as they were
    val had = HashMap<String, String>()
    if (out.exists()) for (l in out.readLines()) Regex("^ \"(\\w+)\": (.*?),?$").find(l)?.let { had[it.groupValues[1]] = it.groupValues[2] }
    fun run(kind: String, f: (Int, Int) -> String) {
        if (only != null && kind !in only) return
        val began = System.nanoTime()
        val tiers = plan.getValue(kind)
        had[kind] = each(tiers.size) { f(it + off, tiers[it]) }.joinToString(",", "[", "]")
        out.writeText(had.toSortedMap().entries.joinToString(",\n", "{\n", "\n}\n") { " \"${it.key}\": ${it.value}" })
        println("$kind ${tiers.size} in ${(System.nanoTime() - began) / 1000000000} s")
    }
    // the first 22 of a kind, one of each tier (the levels of the first countries)
    fun first(kind: String, f: (Int, Int) -> String) {
        if (only != null && kind !in only) return
        had[kind] = each(22) { f(it, it) }.joinToString(",", "[", "]")
        out.writeText(had.toSortedMap().entries.joinToString(",\n", "{\n", "\n}\n") { " \"${it.key}\": ${it.value}" })
        println("$kind done")
    }
    val cubes = (0 until CubeCfg.PLANS).map { it to CubeGen.make(CubeCfg.plan(it, 1)).cubes.size }.sortedBy { it.second }.map { it.first }
    first("bands_first") { i, t -> "[$t,${pick(i + 700, t, target(t, 55), 40) { s, p -> var z: BandPuzzle? = null; if (quick(60) { z = BandGen.make(BandCfg.plan(t, s)) }) Players.tray(z!!.tray, p) else null }}]" }
    run("bands") { i, t -> "[$t,${pick(i, t, target(t, 55), 40) { s, p -> var z: BandPuzzle? = null; if (quick(60) { z = BandGen.make(BandCfg.plan(t, s)) }) Players.tray(z!!.tray, p) else null }}]" }
    first("tiles_first") { i, t -> "[$t,${pick(i + 700, t, target(t, 45), 40) { s, p -> Players.tray(TileGen.make(TileCfg.plan(t, s)).tray, p) }}]" }
    run("tiles") { i, t -> "[$t,${pick(i, t, target(t, 45), 40) { s, p -> Players.tray(TileGen.make(TileCfg.plan(t, s, true)).tray, p) }}]" }
    first("wool_first") { i, t -> "[$t,${pick(i + 700, t, target(t, 38), 50) { s, p -> var z: WoolPuzzle? = null; if (quick(80) { z = WoolGen.make(WoolCfg.plan(t, s)) }) Players.wool(z!!, p) else null }}]" }
    run("wool") { i, t -> "[$t,${pick(i, t, target(t, 38), 50) { s, p -> var z: WoolPuzzle? = null; if (quick(80) { z = WoolGen.make(WoolCfg.plan(t, s, true)) }) Players.wool(z!!, p) else null }}]" }
    first("bus_first") { i, t -> "[$t,${pick(i + 700, t, target(t, 45), 30) { s, p -> var z: BusPuzzle? = null; if (quick(80) { z = BusGen.make(BusCfg.plan(t, s)) }) if (z!!.buses.any { b -> !BusGame(z!!).clear(b.id) }) Players.bus(z!!, p) else null else null }}]" }
    run("bus") { i, t -> "[$t,${pick(i, t, target(t, 45), 30) { s, p -> var z: BusPuzzle? = null; if (quick(80) { z = BusGen.make(BusCfg.plan(t, s)) }) if (z!!.buses.any { b -> !BusGame(z!!).clear(b.id) }) Players.bus(z!!, p) else null else null }}]" }
    run("cubes") { i, t ->
        // the shapes in order of size, never the same one twice in a row
        val k = cubes[(t * (cubes.size - 4) / 21 + (i * 3) % 4).coerceIn(0, cubes.size - 1)]
        val s = (1..30).map { 50000 + i * 211 + it }.sortedBy { s -> CubeGame(CubeGen.make(CubeCfg.plan(k, s))).let { g -> g.puzzle.cubes.indices.count { g.room(it) < 0 } } }[if (t < 5) 14 else if (t < 13) 6 else 1]
        "[$k,$s]"
    }
    run("path") { i, t ->
        val s = (1..40).map { 51000 + i * 97 + it }.sortedByDescending { PathMaze(PathCfg.plan(t, it)).solution.size }[if (t < 6) 20 else if (t < 14) 10 else 4]
        "[$t,$s]"
    }
    run("ropes") { i, t ->
        // the longest way out of a dozen
        var got = -1; var most = 0
        for (n in 0 until 24) { val s = 52000 + i * 113 + n; var p: RopePuzzle? = null; val ok = try { quick(60) { p = RopeGen.make(RopeCfg.plan(t, s)) } } catch (e: IllegalStateException) { false }; if (ok && p!!.solution.size > most) { got = s; most = p!!.solution.size } }
        check(got >= 0) { "ropes $i $t" }
        "[$t,$got]"
    }
    run("rings") { i, t -> var r = ""; for (n in 0 until 12) { val s = 53000 + i * 127 + n; val p = RingGen.search(RingCfg.plan(t, s, -1)); if (p >= 0) { r = "[$t,$s,$p]"; break } }; check(r != "") { "rings $i $t" }; r }
    run("planks") { i, t -> var r = ""; for (n in 0 until 12) { val s = 54000 + i * 131 + n; val p = PlankGen.search(PlankCfg.plan(t, s, -1)); if (p >= 0) { r = "[$t,$s,$p]"; break } }; check(r != "") { "planks $i $t" }; r }
    run("water") { i, t -> stack(i, t, false) }
    run("nuts") { i, t -> stack(i, t, true) }
    run("rects") { i, t -> rects(i, t) }
    run("arrows") { i, t -> arrows(i, t) }
    run("blocks") { i, t -> blocks(i, t) }
    run("match3") { i, t -> match(i, t) }
    pool.shutdown()
    val names = listOf("bus_first" to "BUS_FIRST", "bands_first" to "BANDS_FIRST", "wool_first" to "WOOL_FIRST", "tiles_first" to "TILES_FIRST", "bus" to "BUS", "rings" to "RINGS", "planks" to "PLANKS", "path" to "PATHS", "ropes" to "ROPES", "bands" to "BANDS", "cubes" to "CUBES", "wool" to "WOOL", "tiles" to "TILES")
    fun list(k: String) = Regex("\\d+").findAll(had[k] ?: "").map { it.value }.toList().chunked(24).joinToString(",\n        ") { it.joinToString(", ") }
    File(a[2]).writeText("package com.pugroups.charara.logic\n\n/**\n * The boards after the first 22 of each kind: how hard (0 to 21) and the seed, for rings and boards also which try of the generator.\n * Written by tools/world/Tune.kt, which played them; do not change by hand.\n */\ninternal object MoreBoards {\n" +
        names.joinToString("\n") { "    val ${it.second} = intArrayOf(\n        ${list(it.first)}\n    )" } + "\n}\n")
}
