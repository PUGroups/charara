package com.pugroups.charara.logic

import java.util.PriorityQueue

/**
 * The colour-sorting puzzles: tubes (or bolts) that hold stacks of colours, bottom to top, `cap` units at most. The goal is that
 * every tube is empty or full of one colour. A move needs the target to have room and to be empty or to show the same colour on
 * top. With `single` false the whole top run of one colour is poured, as far as there is room (the coloured water); with
 * `single` true one unit is carried (the nuts on the bolts). Colours are numbered from 1.
 */
class StackSort(val cap: Int, val single: Boolean, start: List<List<Int>>) {
    class Move(val from: Int, val to: Int, val n: Int)

    private val tubes = ArrayList<ArrayList<Int>>()
    private val history = ArrayList<Move>()

    /** How many tubes were added with [addTube] (they are bought, [MORE] at most). */
    var added = 0
        private set

    init { for (t in start) tubes.add(ArrayList(t)) }

    val count: Int get() = tubes.size
    val moves: Int get() = before + history.size
    val canUndo: Boolean get() = history.isNotEmpty()
    val lastMove: Move? get() = history.lastOrNull()

    fun cells(i: Int): List<Int> = tubes[i]
    fun top(i: Int): Int = tubes[i].lastOrNull() ?: 0
    fun free(i: Int): Int = cap - tubes[i].size

    /** Length of the run of equal colours at the top of tube `i`. */
    fun run(i: Int): Int {
        val t = tubes[i]
        if (t.isEmpty()) return 0
        var k = t.size - 1
        while (k > 0 && t[k - 1] == t[k]) k--
        return t.size - k
    }

    /** How many units a move from `a` to `b` would carry; 0 when the move is not allowed. */
    fun units(a: Int, b: Int): Int {
        if (a == b || tubes[a].isEmpty() || free(b) <= 0) return 0
        if (tubes[b].isNotEmpty() && top(b) != top(a)) return 0
        return if (single) 1 else minOf(run(a), free(b))
    }

    fun canMove(a: Int, b: Int): Boolean = units(a, b) > 0

    fun move(a: Int, b: Int): Move? {
        val n = units(a, b)
        if (n == 0) return null
        val c = top(a)
        repeat(n) { tubes[a].removeAt(tubes[a].size - 1); tubes[b].add(c) }
        val m = Move(a, b, n)
        history.add(m)
        return m
    }

    fun undo(): Move? {
        val m = history.removeLastOrNull() ?: return null
        val c = top(m.to)
        repeat(m.n) { tubes[m.to].removeAt(tubes[m.to].size - 1); tubes[m.from].add(c) }
        return m
    }

    /** Moves made before this board was gone on with. */
    private var before = 0

    /**
     * The state to go on from later; null when a bought tube is in use (or all is done). `base` is how many tubes there are without the
     * bought ones. As long as none was bought the moves are kept, so that they can still be taken back.
     */
    fun keep(base: Int): Kept? = when {
        solved -> null
        added == 0 && before == 0 -> mapOf("d" to moves, "h" to history.flatMap { listOf(it.from, it.to) })
        (base until count).any { tubes[it].isNotEmpty() } -> null
        else -> mapOf("d" to moves, "m" to moves, "c" to tubes.take(base).map { it.toList() })
    }

    /** Brings a fresh board to a kept state. */
    fun resume(j: J) {
        if (!j["c"].isNull) {
            val all = j["c"].list.map { Keep.ints(it) }
            require(all.size == count && all.flatten().sorted() == tubes.flatten().sorted() && all.all { it.size <= cap })
            for (i in all.indices) { tubes[i].clear(); tubes[i].addAll(all[i]) }
            before = maxOf(0, j["m"].int)
        } else {
            val h = Keep.ints(j["h"])
            for (i in 0 until h.size / 2) require(move(h[2 * i], h[2 * i + 1]) != null)
        }
        require(!solved)
    }

    /** Puts one more empty tube beside the others. */
    fun addTube() { tubes.add(ArrayList()); added++ }

    fun isDone(i: Int): Boolean = tubes[i].size == cap && tubes[i].all { it == tubes[i][0] }

    /** True when every tube is empty or full of one colour. */
    val solved: Boolean get() = tubes.indices.all { tubes[it].isEmpty() || isDone(it) }

    companion object {
        /** How many tubes can be bought. */
        const val MORE = 2
    }

    fun copy(): StackSort {
        val s = StackSort(cap, single, tubes)
        s.added = added
        return s
    }

    /** No way leads to the end from here, whatever is moved (only said when every way has been looked at). */
    fun dead(): Boolean = !solved && StackSolver.dead(this)

    /** The fewest more tubes, up to `most`, with which the puzzle can still be solved; 0 when that was not found. */
    fun rescue(most: Int): Int = (1..most).firstOrNull { n -> copy().also { s -> repeat(n) { s.addTube() } }.let { StackSolver.solve(it, 8000) != null } } ?: 0

    /** The first move of a way to solve the puzzle from here, or null when none was found (or it is solved already). */
    fun hint(): Move? {
        if (solved) return null
        val path = StackSolver.solve(this) ?: return fallbackHint()
        val s = path.firstOrNull() ?: return null
        val n = units(s.from, s.to)
        return Move(s.from, s.to, n)
    }

    /** When the solver gives up: a move that stacks a colour on the same colour, else any move that does not unmix a tube. */
    private fun fallbackHint(): Move? {
        var best: Move? = null
        var bestScore = -1
        for (a in tubes.indices) for (b in tubes.indices) {
            val n = units(a, b)
            if (n == 0 || isDone(a)) continue
            var score = 1
            if (tubes[b].isNotEmpty()) score += 2
            if (tubes[a].size == n) score += 1
            if (tubes[a].size > n && tubes[a][tubes[a].size - n - 1] == top(a)) score -= 1
            if (score > bestScore) { bestScore = score; best = Move(a, b, n) }
        }
        return best
    }
}

/** Looks for a way to solve a [StackSort] (best first, so it is quick, not shortest). */
object StackSolver {
    class Step(val from: Int, val to: Int)

    private class Node(val t: Array<IntArray>, val n: IntArray, val parent: Node?, val from: Int, val to: Int, val g: Int, val h: Int)

    private fun key(t: Array<IntArray>, n: IntArray): String {
        val codes = IntArray(t.size) { i ->
            var c = n[i]
            for (k in 0 until n[i]) c = c * 16 + t[i][k]
            c
        }
        codes.sort()
        val sb = StringBuilder(codes.size * 2)
        for (c in codes) { sb.append((c ushr 16).toChar()); sb.append((c and 0xFFFF).toChar()) }
        return sb.toString()
    }

    private fun isGoal(t: Array<IntArray>, n: IntArray, cap: Int): Boolean {
        for (i in t.indices) {
            if (n[i] == 0) continue
            if (n[i] != cap) return false
            for (k in 1 until n[i]) if (t[i][k] != t[i][0]) return false
        }
        return true
    }

    /** Units that sit above a different colour, summed over the tubes: what still has to be moved out of the way. */
    private fun heur(t: Array<IntArray>, n: IntArray): Int {
        var h = 0
        for (i in t.indices) {
            if (n[i] == 0) continue
            var k = 1
            while (k < n[i] && t[i][k] == t[i][0]) k++
            h += n[i] - k
        }
        return h
    }

    /** True when all that can be reached from here was looked at, and the goal was not there. */
    fun dead(s: StackSort, maxNodes: Int = 1500): Boolean { var all = false; return search(s, maxNodes) { all = true } == null && all }

    fun solve(s: StackSort, maxNodes: Int = 60000): List<Step>? = search(s, maxNodes) {}

    private fun search(s: StackSort, maxNodes: Int, seenAll: () -> Unit): List<Step>? {
        val cap = s.cap
        val single = s.single
        val t0 = Array(s.count) { i -> IntArray(cap).also { a -> s.cells(i).forEachIndexed { k, v -> a[k] = v } } }
        val n0 = IntArray(s.count) { s.cells(it).size }
        if (isGoal(t0, n0, cap)) return emptyList()
        val open = PriorityQueue<Node>(compareBy<Node> { it.h * 3 + it.g })
        val seen = HashSet<String>()
        val root = Node(t0, n0, null, -1, -1, 0, heur(t0, n0))
        open.add(root)
        seen.add(key(t0, n0))
        var visited = 0
        while (open.isNotEmpty() && visited < maxNodes) {
            val cur = open.poll()
            visited++
            val t = cur.t
            val n = cur.n
            for (a in t.indices) {
                if (n[a] == 0) continue
                val ca = t[a][n[a] - 1]
                var run = 1
                while (run < n[a] && t[a][n[a] - 1 - run] == ca) run++
                val uniform = run == n[a]
                if (uniform && n[a] == cap) continue            // finished: leave it
                for (b in t.indices) {
                    if (a == b || n[b] >= cap) continue
                    if (n[b] > 0 && t[b][n[b] - 1] != ca) continue
                    if (uniform && n[b] == 0) continue          // a whole tube into an empty one gets nowhere
                    val k = if (single) 1 else minOf(run, cap - n[b])
                    val nt = Array(t.size) { if (it == a || it == b) t[it].copyOf() else t[it] }
                    val nn = n.copyOf()
                    repeat(k) { nn[a]--; nt[b][nn[b]] = ca; nn[b]++ }
                    val kk = key(nt, nn)
                    if (!seen.add(kk)) continue
                    val node = Node(nt, nn, cur, a, b, cur.g + 1, heur(nt, nn))
                    if (isGoal(nt, nn, cap)) {
                        val out = ArrayList<Step>()
                        var x: Node? = node
                        while (x != null && x.parent != null) { out.add(Step(x.from, x.to)); x = x.parent }
                        out.reverse()
                        return out
                    }
                    open.add(node)
                }
            }
        }
        if (open.isEmpty()) seenAll()
        return null
    }
}

/** Makes sorting puzzles that can be solved: starts from the solved state and takes random moves backwards. */
object StackGen {
    /**
     * `colors` colours of `cap` units each in as many tubes, plus `empties` empty ones. `scramble` is how many moves are taken
     * backwards (a few times the number of units makes a thorough mix).
     */
    fun make(colors: Int, cap: Int, empties: Int, single: Boolean, seed: Int, scramble: Int = colors * cap * 4): StackSort {
        val rng = Rng(seed)
        val t = ArrayList<ArrayList<Int>>()
        for (c in 1..colors) t.add(ArrayList<Int>().also { l -> repeat(cap) { l.add(c) } })
        repeat(empties) { t.add(ArrayList()) }
        var guard = 0
        while (true) {
            backwards(t, cap, single, rng, scramble)
            val mixed = t.count { it.isNotEmpty() && it.any { c -> c != it[0] } }
            if (mixed >= minOf(colors, 3) || guard++ > 6) break
        }
        return StackSort(cap, single, t)
    }

    private fun top(t: List<Int>) = t.last()

    /** One step backwards must be the exact opposite of a move that is allowed forwards, so the result stays solvable. */
    private fun backwards(t: ArrayList<ArrayList<Int>>, cap: Int, single: Boolean, rng: Rng, steps: Int) {
        var done = 0
        var tries = 0
        while (done < steps && tries < steps * 40) {
            tries++
            val b = rng.int(t.size)
            val tb = t[b]
            if (tb.isEmpty()) continue
            val c = top(tb)
            var r = 1
            while (r < tb.size && tb[tb.size - 1 - r] == c) r++
            val k: Int
            if (single) {
                // the unit must have the same colour below it (or nothing), or the forward move would not be allowed
                if (!(tb.size == 1 || tb[tb.size - 2] == c)) continue
                k = 1
            } else {
                val pick = 1 + rng.int(r)
                // all of a run may go only if the tube is then empty; otherwise some of it must stay behind
                if (pick == r && tb.size != r) continue
                k = pick
            }
            val a = rng.int(t.size)
            if (a == b) continue
            val ta = t[a]
            if (cap - ta.size < k) continue
            if (!single && ta.isNotEmpty() && top(ta) == c) continue
            repeat(k) { tb.removeAt(tb.size - 1); ta.add(c) }
            done++
        }
    }
}
