package com.pugroups.charara.logic

import java.util.TreeMap

/** Special tiles: a clearer of its row (H) or column (V), a 3x3 blast (B) and the colour bomb (C). */
enum class Sp(val code: String) { NONE(""), H("h"), V("v"), B("b"), C("c") }

class Tile(val id: Int, var k: Int, var sp: Sp)

data class Pos(val r: Int, val c: Int)

class Cleared(val id: Int, val r: Int, val c: Int, val k: Int, val sp: Sp)
class Made(val id: Int, val r: Int, val c: Int, val k: Int, val sp: Sp)
class Dropped(val id: Int, val r: Int, val c: Int)
class Fall(val id: Int, val r0: Int, val c0: Int, val r1: Int, val c1: Int)
class Spawn(val id: Int, val k: Int, val r0: Int, val c0: Int, val r1: Int, val c1: Int)
class Moved(val id: Int, val r: Int, val c: Int)

/** What the view animates, in order. */
sealed class MatchEvent {
    class Bad(val a: Pos, val b: Pos) : MatchEvent()
    class Swap(val a: Pos, val b: Pos) : MatchEvent()
    /** One cascade step: tiles cleared, special tiles made, lanterns collected, tiles falling and new tiles entering. */
    class Wave : MatchEvent() {
        var chain = 0
        val clear = ArrayList<Cleared>()
        val make = ArrayList<Made>()
        val drop = ArrayList<Dropped>()
        val fall = ArrayList<Fall>()
        val spawn = ArrayList<Spawn>()
        var score = 0
    }
    class Shuffle(val pos: List<Moved>) : MatchEvent()
    class End(val result: String) : MatchEvent()
}

class SwapResult(val ok: Boolean, val events: List<MatchEvent>)

class GoalState(val t: String, val k: Int, val have: Int, val need: Int)

/** The whole state of one match-3 level. [rng] is the random seed kept inside it, so a level replays identically. */
class MatchState(val cfg: MatchCfg) {
    val w = cfg.w
    val h = cfg.h
    val m = Array(h) { IntArray(w) }                  // 1 where there is a cell
    val g = Array(h) { arrayOfNulls<Tile>(w) }
    val jl = Array(h) { IntArray(w) }                 // jelly layers left on each cell
    var moves = cfg.moves
    var score = 0
    var nextId = 1
    var rng = cfg.seed
    var over: String? = null
    var spawned = 0
    val col = IntArray(cfg.kinds)                     // tiles cleared per colour
    var jelly = 0                                     // jelly layers still on the board
    var drop = 0                                      // lanterns delivered

    fun copy(): MatchState {
        val n = MatchState(cfg)
        for (r in 0 until h) for (c in 0 until w) {
            n.m[r][c] = m[r][c]
            n.jl[r][c] = jl[r][c]
            val t = g[r][c]
            n.g[r][c] = if (t == null) null else Tile(t.id, t.k, t.sp)
        }
        n.moves = moves; n.score = score; n.nextId = nextId; n.rng = rng; n.over = over; n.spawned = spawned
        for (i in col.indices) n.col[i] = col[i]
        n.jelly = jelly; n.drop = drop
        return n
    }
}

object Match {
    const val WILD = -1      // colour bomb
    const val DROP = -2      // lantern that must reach the bottom

    private enum class Probe { NO, MATCH, COMBO }

    /** A straight line of 3+ equal tiles: d is 'h' or 'v'. */
    class Run(val d: Char, val k: Int, val cells: List<Pos>)

    /** Runs that share a tile: they clear together and may turn into one special tile. */
    class Group(val k: Int, val runs: List<Run>, val cells: List<Pos>)
    private class Make(val r: Int, val c: Int, val k: Int, val sp: Sp)
    private class First(val pref: List<Pos>) {
        var all: TreeMap<Int, Pos>? = null
        var skip: Set<Int>? = null
    }
    private class Fresh(val r: Int, val c: Int, val i: Int, val n: Int, val top: Int)

    private fun rngOf(s: MatchState): Rng = Rng(s.rng)
    private fun ok(s: MatchState, r: Int, c: Int) = r >= 0 && c >= 0 && r < s.h && c < s.w && s.m[r][c] == 1
    private fun at(s: MatchState, r: Int, c: Int): Tile? = if (ok(s, r, c)) s.g[r][c] else null
    private fun key(r: Int, c: Int) = r * 64 + c

    /** Checks a level config; returns a list of problems (empty = fine). Each column must be one contiguous run of cells. */
    fun validate(cfg: MatchCfg): List<String> {
        val bad = ArrayList<String>()
        if (!(cfg.w in 4..9 && cfg.h in 4..9)) bad.add("size")
        if (cfg.kinds !in 3..6) bad.add("kinds")
        if (cfg.moves <= 0) bad.add("moves")
        if (cfg.goals.isEmpty()) bad.add("goals")
        val mask = cfg.mask
        if (mask.isNotEmpty() && (mask.size != cfg.h || mask.any { it.length != cfg.w })) bad.add("mask size")
        for (c in 0 until cfg.w) {
            var state = 0
            for (r in 0 until cfg.h) {
                val cell = if (mask.isNotEmpty() && r < mask.size && c < mask[r].length) mask[r][c] != '#' else true
                if (cell && state == 0) state = 1
                else if (!cell && state == 1) state = 2
                else if (cell && state == 2) { bad.add("column $c is split"); break }
            }
        }
        for (g in cfg.goals) {
            if (g.t == "color" && !(g.k >= 0 && g.k < cfg.kinds)) bad.add("goal colour")
            if (g.t == "drop" && g.n <= 0) bad.add("goal drop")
        }
        return bad
    }

    // ---------- creation ----------
    fun create(cfg: MatchCfg): MatchState {
        val s = MatchState(cfg)
        for (r in 0 until cfg.h) for (c in 0 until cfg.w) {
            s.m[r][c] = if (cfg.mask.isNotEmpty() && cfg.mask[r][c] == '#') 0 else 1
            val j = if (r < cfg.jelly.size && c < cfg.jelly[r].length) cfg.jelly[r][c] else '.'
            val n = if (s.m[r][c] == 1 && j in '1'..'3') j - '0' else 0
            s.jl[r][c] = n
            s.jelly += n
        }
        val rng = rngOf(s)
        for (tries in 0 until 80) {
            fill(s, rng)
            if (moves(s).isNotEmpty()) break
        }
        // lantern levels start with their lanterns already hanging in the top row, in different columns
        val want = cfg.goals.fold(0) { a, g -> if (g.t == "drop") a + g.n else a }
        if (want > 0) {
            val cols = ArrayList<Pos>()
            for (c in 0 until s.w) for (r in 0 until s.h) if (s.m[r][c] == 1) { cols.add(Pos(r, c)); break }
            rng.shuffle(cols)
            for (p in cols.take(want)) { s.g[p.r][p.c] = Tile(s.nextId++, DROP, Sp.NONE); s.spawned++ }
        }
        s.rng = rng.s
        return s
    }

    /** Random fill with no ready-made run of three. */
    private fun fill(s: MatchState, rng: Rng) {
        for (r in 0 until s.h) for (c in 0 until s.w) {
            if (s.m[r][c] == 0) { s.g[r][c] = null; continue }
            val ban = HashSet<Int>()
            val a = at(s, r, c - 1); val b = at(s, r, c - 2); val u = at(s, r - 1, c); val v = at(s, r - 2, c)
            if (a != null && b != null && a.k == b.k) ban.add(a.k)
            if (u != null && v != null && u.k == v.k) ban.add(u.k)
            var k: Int
            var n = 0
            do { k = rng.int(s.cfg.kinds); n++ } while (ban.contains(k) && n < 30)
            s.g[r][c] = Tile(s.nextId++, k, Sp.NONE)
        }
    }

    // ---------- matching ----------
    /** Runs of 3+ equal colours, merged into groups that share a tile. */
    fun groups(s: MatchState): List<Group> {
        val runs = ArrayList<Run>()
        for (r in 0 until s.h) {
            var c = 0
            while (c < s.w) {
                val t = at(s, r, c)
                if (t == null || t.k < 0) { c++; continue }
                var e = c + 1
                while (e < s.w && at(s, r, e) != null && at(s, r, e)!!.k == t.k) e++
                if (e - c >= 3) runs.add(Run('h', t.k, (c until e).map { Pos(r, it) }))
                c = e
            }
        }
        for (c in 0 until s.w) {
            var r = 0
            while (r < s.h) {
                val t = at(s, r, c)
                if (t == null || t.k < 0) { r++; continue }
                var e = r + 1
                while (e < s.h && at(s, e, c) != null && at(s, e, c)!!.k == t.k) e++
                if (e - r >= 3) runs.add(Run('v', t.k, (r until e).map { Pos(it, c) }))
                r = e
            }
        }
        val par = IntArray(runs.size) { it }
        fun find(i0: Int): Int {
            var i = i0
            while (par[i] != i) { par[i] = par[par[i]]; i = par[i] }
            return i
        }
        val owner = HashMap<Int, Int>()
        runs.forEachIndexed { i, run ->
            for (p in run.cells) {
                val q = key(p.r, p.c)
                val o = owner[q]
                if (o == null) owner[q] = i else par[find(i)] = find(o)
            }
        }
        val out = TreeMap<Int, MutableList<Run>>()
        runs.forEachIndexed { i, run -> out.getOrPut(find(i)) { ArrayList() }.add(run) }
        return out.values.map { rs ->
            val seen = HashSet<Int>()
            val cells = ArrayList<Pos>()
            for (run in rs) for (p in run.cells) if (seen.add(key(p.r, p.c))) cells.add(p)
            Group(rs[0].k, rs, cells)
        }
    }

    /** What a group turns into (4 in a row: striped, 5: colour bomb, L/T/+: 3x3 bomb) and where it appears. */
    private fun makeOf(g: Group, pref: List<Pos>?): Make? {
        var longest = g.runs[0]
        for (r in g.runs) if (r.cells.size > longest.cells.size) longest = r
        val hasH = g.runs.any { it.d == 'h' }
        val hasV = g.runs.any { it.d == 'v' }
        var sp = Sp.NONE
        var k = g.k
        if (longest.cells.size >= 5) { sp = Sp.C; k = WILD }
        else if (hasH && hasV) sp = Sp.B
        else if (longest.cells.size == 4) sp = if (longest.d == 'h') Sp.V else Sp.H
        if (sp == Sp.NONE) return null
        var where: Pos? = null
        if (pref != null) for (p in pref) if (where == null && g.cells.any { it.r == p.r && it.c == p.c }) where = Pos(p.r, p.c)
        if (where == null && sp == Sp.B) {
            for (p in g.cells) {
                if (where != null) break
                val inH = g.runs.any { it.d == 'h' && it.cells.any { q -> q.r == p.r && q.c == p.c } }
                val inV = g.runs.any { it.d == 'v' && it.cells.any { q -> q.r == p.r && q.c == p.c } }
                if (inH && inV) where = p
            }
        }
        if (where == null) where = longest.cells[(longest.cells.size - 1) / 2]
        return Make(where.r, where.c, k, sp)
    }

    // ---------- clearing ----------
    private fun mostCommon(s: MatchState): Int {
        val n = IntArray(s.cfg.kinds)
        for (r in 0 until s.h) for (c in 0 until s.w) { val t = at(s, r, c); if (t != null && t.k >= 0) n[t.k]++ }
        var best = 0
        for (k in n.indices) if (n[k] > n[best]) best = k
        return best
    }

    /** Adds the blast of every special tile in the set (and of the specials those blasts hit). skip = tile ids to leave alone. */
    private fun expand(s: MatchState, set: TreeMap<Int, Pos>, skip: Set<Int>?) {
        val queue = ArrayList<Pos>(set.values)
        val used = HashSet<Int>()
        fun add(r: Int, c: Int) {
            if (!ok(s, r, c)) return
            val q = key(r, c)
            if (!set.containsKey(q)) {
                set[q] = Pos(r, c)
                val t = at(s, r, c)
                if (t != null && t.sp != Sp.NONE) queue.add(Pos(r, c))
            }
        }
        while (queue.isNotEmpty()) {
            val p = queue.removeAt(queue.size - 1)
            val t = at(s, p.r, p.c)
            if (t == null || t.sp == Sp.NONE || used.contains(t.id) || (skip != null && skip.contains(t.id))) continue
            used.add(t.id)
            when (t.sp) {
                Sp.H -> for (c in 0 until s.w) add(p.r, c)
                Sp.V -> for (r in 0 until s.h) add(r, p.c)
                Sp.B -> for (dr in -1..1) for (dc in -1..1) add(p.r + dr, p.c + dc)
                Sp.C -> {
                    val k = mostCommon(s)
                    for (r in 0 until s.h) for (c in 0 until s.w) { val u = at(s, r, c); if (u != null && u.k == k) add(r, c) }
                }
                Sp.NONE -> {}
            }
        }
    }

    private fun clearCells(s: MatchState, set: TreeMap<Int, Pos>, makes: List<Make>, wave: MatchEvent.Wave, chain: Int) {
        var n = 0
        for (p in set.values) {
            val t = s.g[p.r][p.c] ?: continue
            if (t.k >= 0) s.col[t.k]++
            if (s.jl[p.r][p.c] > 0) { s.jl[p.r][p.c]--; s.jelly-- }
            wave.clear.add(Cleared(t.id, p.r, p.c, t.k, t.sp))
            s.g[p.r][p.c] = null
            n++
        }
        for (m in makes) {
            val t = Tile(s.nextId++, m.k, m.sp)
            s.g[m.r][m.c] = t
            wave.make.add(Made(t.id, m.r, m.c, m.k, m.sp))
        }
        val gain = n * 10 * chain + makes.size * 40
        s.score += gain
        wave.score = gain
    }

    // ---------- gravity ----------
    private fun lanternWanted(s: MatchState): Int {
        val need = s.cfg.goals.fold(0) { a, g -> if (g.t == "drop") a + g.n else a }
        if (need == 0) return 0
        var onBoard = 0
        for (r in 0 until s.h) for (c in 0 until s.w) { val t = at(s, r, c); if (t != null && t.k == DROP) onBoard++ }
        return need - s.drop - onBoard
    }

    /** Longest line of colour k through (r, c) if a tile of that colour stood there (counts only tiles already in place). */
    private fun lineThrough(s: MatchState, r: Int, c: Int, k: Int): Int {
        var best = 1
        for (d in arrayOf(intArrayOf(0, 1), intArrayOf(1, 0))) {
            var n = 1
            for (sg in intArrayOf(-1, 1)) {
                var rr = r + sg * d[0]
                var cc = c + sg * d[1]
                var t = at(s, rr, cc)
                while (t != null && t.k == k) { n++; rr += sg * d[0]; cc += sg * d[1]; t = at(s, rr, cc) }
            }
            if (n > best) best = n
        }
        return best
    }

    /** Gravity first (every column), then refill from the bottom row up. Most new tiles dodge ready-made runs, a few do not,
     *  so cascades happen now and then instead of every move. */
    private fun settle(s: MatchState, rng: Rng, wave: MatchEvent.Wave) {
        val fresh = ArrayList<Fresh>()
        for (c in 0 until s.w) {
            val rows = ArrayList<Int>()
            for (r in 0 until s.h) if (s.m[r][c] == 1) rows.add(r)
            if (rows.isEmpty()) continue
            var wi = rows.size - 1
            for (i in rows.size - 1 downTo 0) {
                val t = s.g[rows[i]][c]
                if (t == null) continue
                if (i != wi) {
                    wave.fall.add(Fall(t.id, rows[i], c, rows[wi], c))
                    s.g[rows[wi]][c] = t
                    s.g[rows[i]][c] = null
                }
                wi--
            }
            val n = wi + 1
            for (i in wi downTo 0) fresh.add(Fresh(rows[i], c, i, n, rows[0]))
        }
        fresh.sortWith(compareByDescending<Fresh> { it.r }.thenBy { it.c })
        for (f in fresh) {
            var k = rng.int(s.cfg.kinds)
            val want = lanternWanted(s)
            if (want > 0 && (f.r == f.top || f.i == 0) && (rng.next() < 0.22 || s.spawned % 9 == 8)) k = DROP
            else if (rng.next() < 0.9) {
                var tries = 0
                while (tries < 8 && lineThrough(s, f.r, f.c, k) >= 3) { k = rng.int(s.cfg.kinds); tries++ }
            }
            s.spawned++
            val t = Tile(s.nextId++, k, Sp.NONE)
            s.g[f.r][f.c] = t
            wave.spawn.add(Spawn(t.id, k, f.top - (f.n - f.i), f.c, f.r, f.c))
        }
    }

    private fun collect(s: MatchState, wave: MatchEvent.Wave): Boolean {
        var any = false
        for (c in 0 until s.w) {
            var last = -1
            for (r in 0 until s.h) if (s.m[r][c] == 1) last = r
            val t = if (last >= 0) s.g[last][c] else null
            if (t != null && t.k == DROP) {
                wave.drop.add(Dropped(t.id, last, c))
                s.g[last][c] = null
                s.drop++
                any = true
            }
        }
        return any
    }

    // ---------- one move ----------
    private fun swapTiles(s: MatchState, a: Pos, b: Pos) {
        val t = s.g[a.r][a.c]
        s.g[a.r][a.c] = s.g[b.r][b.c]
        s.g[b.r][b.c] = t
    }

    private fun adjacent(a: Pos, b: Pos) = Math.abs(a.r - b.r) + Math.abs(a.c - b.c) == 1

    /** Is swapping a and b a real move? COMBO for special combinations, MATCH for a plain match, else NO. */
    private fun probe(s: MatchState, a: Pos, b: Pos): Probe {
        if (!adjacent(a, b) || !ok(s, a.r, a.c) || !ok(s, b.r, b.c)) return Probe.NO
        val x = s.g[a.r][a.c]
        val y = s.g[b.r][b.c]
        if (x == null || y == null) return Probe.NO
        if (x.sp == Sp.C || y.sp == Sp.C) {
            return if ((x.sp == Sp.C && y.sp == Sp.C) || x.k >= 0 || y.k >= 0) Probe.COMBO else Probe.NO
        }
        if (x.sp != Sp.NONE && y.sp != Sp.NONE) return Probe.COMBO
        swapTiles(s, a, b)
        // a plain match, or a lantern stepping down: swapping it with the tile under it needs no match, so it can never get stuck
        val good = groups(s).isNotEmpty() || sank(s, a, b)
        swapTiles(s, a, b)
        return if (good) Probe.MATCH else Probe.NO
    }

    /** After the swap: did a lantern just move one cell down? */
    private fun sank(s: MatchState, a: Pos, b: Pos): Boolean {
        if (a.c != b.c) return false
        val low = if (a.r > b.r) a else b
        val t = s.g[low.r][low.c]
        return t != null && t.k == DROP
    }

    /** Every swap that is a real move, scanning rows then columns. */
    fun moves(s: MatchState): List<Pair<Pos, Pos>> {
        val out = ArrayList<Pair<Pos, Pos>>()
        for (r in 0 until s.h) for (c in 0 until s.w) {
            if (s.m[r][c] == 0) continue
            for (q in arrayOf(intArrayOf(r, c + 1), intArrayOf(r + 1, c))) {
                val a = Pos(r, c)
                val b = Pos(q[0], q[1])
                if (probe(s, a, b) != Probe.NO) out.add(Pair(a, b))
            }
        }
        return out
    }

    private fun resolve(s: MatchState, rng: Rng, events: MutableList<MatchEvent>, start: First?) {
        var first = start
        var chain = 0
        var guard = 0
        while (guard++ < 60) {
            val wave = MatchEvent.Wave()
            val gs = groups(s)
            val set = TreeMap<Int, Pos>()
            val makes = ArrayList<Make>()
            var skip: Set<Int>? = null
            if (first != null && first.all != null) { skip = first.skip; set.putAll(first.all!!) }
            for (g in gs) {
                for (p in g.cells) set[key(p.r, p.c)] = p
                val m = makeOf(g, first?.pref)
                if (m != null) makes.add(m)
            }
            first = null
            if (set.isNotEmpty()) {
                chain++
                wave.chain = chain
                expand(s, set, skip)
                clearCells(s, set, makes, wave, chain)
                settle(s, rng, wave)
                events.add(wave)
                continue
            }
            if (collect(s, wave)) {
                wave.chain = chain
                settle(s, rng, wave)
                events.add(wave)
                continue
            }
            break
        }
    }

    private fun goalsMet(s: MatchState): Boolean = goals(s).all { it.have >= it.need }

    /** Plays a swap. A refused swap changes nothing and costs no move. */
    fun swap(s: MatchState, a: Pos, b: Pos): SwapResult {
        if (s.over != null) return SwapResult(false, emptyList())
        val p = probe(s, a, b)
        if (p == Probe.NO) return SwapResult(false, listOf(MatchEvent.Bad(a, b)))
        val rng = rngOf(s)
        val events = ArrayList<MatchEvent>()
        events.add(MatchEvent.Swap(a, b))
        swapTiles(s, a, b)
        s.moves--
        val first = First(listOf(a, b))
        if (p == Probe.COMBO) {
            val x = s.g[a.r][a.c]!!
            val y = s.g[b.r][b.c]!!
            val all = TreeMap<Int, Pos>()
            val skip = HashSet<Int>()
            val bombs = listOf(x, y).filter { it.sp == Sp.C }
            if (bombs.isNotEmpty()) {
                val other = if (x.sp == Sp.C) y else x
                for (t in bombs) skip.add(t.id)
                for (q in listOf(a, b)) if (s.g[q.r][q.c]!!.sp == Sp.C) all[key(q.r, q.c)] = Pos(q.r, q.c)
                for (r in 0 until s.h) for (c in 0 until s.w) {
                    val t = at(s, r, c)
                    if (t != null && (bombs.size == 2 || (other.k >= 0 && t.k == other.k))) all[key(r, c)] = Pos(r, c)
                }
            } else {
                all[key(a.r, a.c)] = Pos(a.r, a.c)
                all[key(b.r, b.c)] = Pos(b.r, b.c)
            }
            first.all = all
            first.skip = skip
        }
        resolve(s, rng, events, first)
        if (goalsMet(s)) s.over = "win"
        else if (s.moves <= 0) s.over = "lose"
        else if (moves(s).isEmpty()) shuffle(s, rng, events)
        val over = s.over
        if (over != null) events.add(MatchEvent.End(over))
        s.rng = rng.s
        return SwapResult(true, events)
    }

    /**
     * A power bought with coins (it costs no move): 0 reshuffles the gems, 1 blows up every gem of the commonest colour,
     * 2 blows up the whole board. Goals count what is cleared, and the board is filled again.
     */
    fun power(s: MatchState, kind: Int): SwapResult {
        if (s.over != null || kind !in 0..2) return SwapResult(false, emptyList())
        val rng = rngOf(s)
        val events = ArrayList<MatchEvent>()
        if (kind == 0) shuffle(s, rng, events)
        else {
            val all = TreeMap<Int, Pos>()
            val k = mostCommon(s)
            for (r in 0 until s.h) for (c in 0 until s.w) {
                val t = at(s, r, c) ?: continue
                if (kind == 2 || t.k == k) all[key(r, c)] = Pos(r, c)
            }
            if (all.isEmpty()) return SwapResult(false, emptyList())
            val first = First(emptyList())
            first.all = all
            first.skip = emptySet()
            resolve(s, rng, events, first)
            if (goalsMet(s)) s.over = "win"
            else if (s.moves <= 0) s.over = "lose"
            else if (moves(s).isEmpty()) shuffle(s, rng, events)
        }
        val over = s.over
        if (over != null) events.add(MatchEvent.End(over))
        s.rng = rng.s
        return SwapResult(true, events)
    }

    private fun shuffle(s: MatchState, rng: Rng, events: MutableList<MatchEvent>) {
        val cells = ArrayList<Pos>()
        for (r in 0 until s.h) for (c in 0 until s.w) { val t = at(s, r, c); if (t != null && t.k >= 0) cells.add(Pos(r, c)) }
        for (n in 0 until 120) {
            if (n < 60) {
                val tiles = cells.map { s.g[it.r][it.c]!! }.toMutableList()
                rng.shuffle(tiles)
                cells.forEachIndexed { i, p -> s.g[p.r][p.c] = tiles[i] }
            } else {
                for (p in cells) { val t = s.g[p.r][p.c]!!; t.k = rng.int(s.cfg.kinds); t.sp = Sp.NONE }
            }
            if (groups(s).isEmpty() && moves(s).isNotEmpty()) break
        }
        events.add(MatchEvent.Shuffle(cells.map { Moved(s.g[it.r][it.c]!!.id, it.r, it.c) }))
    }

    // ---------- information for the view ----------
    fun goals(s: MatchState): List<GoalState> = s.cfg.goals.map { g ->
        when (g.t) {
            "score" -> GoalState("score", 0, minOf(s.score, g.n), g.n)
            "color" -> GoalState("color", g.k, minOf(s.col[g.k], g.n), g.n)
            "jelly" -> {
                var total = 0
                for (row in s.cfg.jelly) for (ch in row) if (ch in '1'..'3') total += ch - '0'
                GoalState("jelly", 0, total - s.jelly, total)
            }
            else -> GoalState("drop", 0, minOf(s.drop, g.n), g.n)
        }
    }

    private fun lanternDepth(s: MatchState): Int {
        var d = s.drop * s.h   // a collected lantern counts as having reached the floor
        for (r in 0 until s.h) for (c in 0 until s.w) { val t = at(s, r, c); if (t != null && t.k == DROP) d += r }
        return d
    }

    /** A good move, judged on a copy that is dealt a DIFFERENT future than the real one: it is advice, not a prophecy. */
    fun hint(s: MatchState): Pair<Pos, Pos>? {
        var best: Pair<Pos, Pos>? = null
        var bv = -1e9
        val blind = s.rng xor 0x9e3779b9L.toInt()
        val was = goals(s)
        val depth0 = lanternDepth(s)
        val hasDrop = s.cfg.goals.any { it.t == "drop" }
        for (m in moves(s)) {
            val c = s.copy()
            c.rng = blind
            val res = swap(c, m.first, m.second)
            var v = (c.score - s.score).toDouble() + (if (res.events.any { it is MatchEvent.Wave && it.make.isNotEmpty() }) 40 else 0)
            val now = goals(c)
            now.forEachIndexed { i, g ->
                v += (g.have - was[i].have) * (when (g.t) { "score" -> 0.2; "drop" -> 100.0; "jelly" -> 25.0; else -> 12.0 })
            }
            if (hasDrop) v += (lanternDepth(c) - depth0) * 45
            if (v > bv) { bv = v; best = m }
        }
        return best
    }

    /** 3 stars with plenty of moves left, 2 with some, 1 for a close win. */
    fun stars(s: MatchState): Int {
        if (s.over != "win") return 0
        val r = s.moves.toDouble() / s.cfg.moves
        return if (r >= 0.3) 3 else if (r >= 0.12) 2 else 1
    }
}
