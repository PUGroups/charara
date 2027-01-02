package com.pugroups.charara.logic

/** Andalusia. A carved star in square pieces: a pin in a corner turns the four pieces round it. A piece is its home * 4 + how often it is turned. */
class CarveLand(val n: Int, override val start: IntArray, override val way: List<Int>, override val budget: Int) : Land() {
    override fun step(s: IntArray, m: Int): IntArray? { if (m !in 0 until (n - 1) * (n - 1)) return null; return turn(n, s, m) }
    /** The star looks the same after a quarter turn, so a piece also fits where its home would come to lie. */
    override fun done(s: IntArray) = s.indices.all { p -> var x = s[p] / 4 % n; var y = s[p] / 4 / n; repeat(s[p] % 4) { val q = x; x = n - 1 - y; y = q }; y * n + x == p }
    override fun moves(s: IntArray) = (0 until (n - 1) * (n - 1)).toList()
    override fun undo(m: Int) = listOf(m, m, m)
    override fun rest(s: IntArray) = search(s, if (n == 3) 20000 else 12000)
    companion object {
        /** The four pieces round pin m go one place on, to the right. */
        fun turn(n: Int, s: IntArray, m: Int): IntArray { val a = m / (n - 1) * n + m % (n - 1); val r = s.copyOf(); fun q(p: Int) = p / 4 * 4 + (p + 1) % 4
            r[a + 1] = q(s[a]); r[a + n + 1] = q(s[a + 1]); r[a + n] = q(s[a + n + 1]); r[a] = q(s[a + n]); return r }
        fun make(k: Int): CarveLand = Lands.first(LevelType.CARVE, k) { rng -> val n = if (k < 2) 3 else 4; val steps = intArrayOf(2, 4, 4)[k]
            var s = IntArray(n * n) { it * 4 }; val way = ArrayList<Int>(); var last = -1
            repeat(steps) { var m = rng.int((n - 1) * (n - 1)); while (m == last) m = rng.int((n - 1) * (n - 1)); last = m; repeat(3) { s = turn(n, s, m) }; way.add(0, m) }
            val l = CarveLand(n, s, way, steps + intArrayOf(4, 5, 4)[k]); val r = l.rest(s); if (r == null || r.size < steps) null else l }
    }
}

/** Algeria. Rocks in a gorge, each with an arm that is a bridge to the rock it points to; arms of one colour turn together. State: the turns of the colours, then where the cart is. */
class GorgeLand(val w: Int, val h: Int, val rock: BooleanArray, val arm: IntArray, val color: IntArray, val colors: Int, val from: Int, val to: Int, override val way: List<Int>, override val budget: Int) : Land() {
    override val start = IntArray(colors + 1).also { it[colors] = from }
    fun dir(s: IntArray, c: Int) = (arm[c] + s[color[c]]) and 3
    /** The rock to which the arm of c leads, or -1. */
    fun next(s: IntArray, c: Int): Int { val d = dir(s, c); val x = c % w + intArrayOf(0, 1, 0, -1)[d]; val y = c / w + intArrayOf(-1, 0, 1, 0)[d]; return if (x in 0 until w && y in 0 until h && rock[y * w + x]) y * w + x else -1 }
    override fun step(s: IntArray, m: Int): IntArray? = if (m in 0 until colors) s.copyOf().also { it[m] = (it[m] + 1) and 3 } else if (m == GO) next(s, s[colors]).let { t -> if (t < 0) null else s.copyOf().also { it[colors] = t } } else null
    override fun done(s: IntArray) = s[colors] == to
    override fun moves(s: IntArray) = (0 until colors).toList() + GO
    companion object { const val GO = 9
        fun make(k: Int): GorgeLand = Lands.first(LevelType.GORGE, k) { rng -> val w = if (k == 0) 3 else 4; val h = if (k == 0) 4 else 5; val cs = intArrayOf(2, 3, 4)[k]
            val rock = BooleanArray(w * h) { rng.int(100) < 80 }; val from = (h - 1) * w + rng.int(w); val to = rng.int(w); rock[from] = true; rock[to] = true
            val l = GorgeLand(w, h, rock, IntArray(w * h) { rng.int(4) }, IntArray(w * h) { rng.int(cs) }, cs, from, to, emptyList(), 0); val r = l.rest(l.start)
            if (r == null || r.size !in intArrayOf(7, 12, 16)[k]..intArrayOf(10, 16, 24)[k]) null else GorgeLand(w, h, rock, l.arm, l.color, cs, from, to, r, r.size + intArrayOf(6, 6, 5)[k]) }
    }
}

/** Egypt. A pyramid of numbered stones: each carries the sum of the two below it. Row 0 is the lowest. */
class PyramidLand(val base: Int, answer: IntArray, given: BooleanArray, budget: Int) : SetLand(answer, given, budget) {
    /** The stones that are still lying about, smallest first. */
    fun pile(s: IntArray) = answer.indices.filter { s[it] < 0 }.map { answer[it] }.sorted()
    companion object {
        fun at(base: Int, row: Int, x: Int): Int { var a = 0; for (r in 0 until row) a += base - r; return a + x }
        fun make(k: Int): PyramidLand = Lands.first(LevelType.PYRAMID, k) { rng -> val b = 3 + k; val n = b * (b + 1) / 2; val v = IntArray(n)
            for (x in 0 until b) v[x] = 1 + rng.int(intArrayOf(5, 4, 3)[k]); for (r in 1 until b) for (x in 0 until b - r) v[at(b, r, x)] = v[at(b, r - 1, x)] + v[at(b, r - 1, x + 1)]
            if (v.max() > 31) return@first null
            // given away one after the other, as long as the rest can be found by adding and taking away
            val given = BooleanArray(n) { true }
            for (c in rng.shuffle((0 until n).toMutableList())) { given[c] = false; if (!found(b, given)) given[c] = true }
            if (given.count { !it } < intArrayOf(3, 6, 9)[k]) null else PyramidLand(b, v, given, 3) }
        private fun found(b: Int, given: BooleanArray): Boolean { val g = given.copyOf(); var more = true
            while (more) { more = false; for (r in 1 until b) for (x in 0 until b - r) { val t = intArrayOf(at(b, r, x), at(b, r - 1, x), at(b, r - 1, x + 1)); if (t.count { g[it] } == 2) { for (i in t) g[i] = true; more = true } } }
            return g.all { it } }
    }
}

/** Syria. Basins beside the river, filled by water wheels: fill one, empty one, or let one run into another until that is full. Move: from * 8 + to, 7 is the river. */
class NoriaLand(val cap: IntArray, val goal: Int, override val way: List<Int>, override val budget: Int) : Land() {
    override val start = IntArray(cap.size)
    override fun step(s: IntArray, m: Int): IntArray? { val a = m / 8; val b = m % 8; if (a == b || (a != 7 && a !in s.indices) || (b != 7 && b !in s.indices)) return null
        val r = s.copyOf()
        if (a == 7) { if (s[b] == cap[b]) return null; r[b] = cap[b] } else if (b == 7) { if (s[a] == 0) return null; r[a] = 0 } else { val q = minOf(s[a], cap[b] - s[b]); if (q == 0) return null; r[a] -= q; r[b] += q }
        return r }
    override fun done(s: IntArray) = s.any { it == goal }
    override fun moves(s: IntArray) = s.indices.flatMap { a -> listOf(56 + a, a * 8 + 7) + s.indices.filter { it != a }.map { a * 8 + it } }
    companion object { fun make(k: Int): NoriaLand = Lands.first(LevelType.NORIA, k) { rng -> val n = if (k < 2) 2 else 3; val cap = IntArray(n) { 3 + rng.int(intArrayOf(5, 7, 10)[k]) }.also { it.sortDescending() }
        if (cap.toSet().size < n) return@first null
        val goal = 1 + rng.int(cap[0] - 1); if (goal in cap) return@first null
        val r = NoriaLand(cap, goal, emptyList(), 0).let { it.rest(it.start) }; if (r == null || r.size !in intArrayOf(4, 6, 6)[k]..intArrayOf(5, 8, 9)[k]) null else NoriaLand(cap, goal, r, r.size + intArrayOf(5, 4, 4)[k]) } }
}

/** Gaza. A torn net is mended with one thread: every mesh is sewn once. State: the knots in the order in which the thread came to them. Going back one knot undoes it. */
class NetsLand(val w: Int, val h: Int, val edges: List<IntArray>, override val way: List<Int>, override val budget: Int) : Land() {
    override val start = IntArray(0)
    private val set = edges.map { key(it[0], it[1]) }.toSet()
    private fun key(a: Int, b: Int) = minOf(a, b) * 100 + maxOf(a, b)
    val knots = edges.flatMap { it.toList() }.toSet()
    fun sewn(s: IntArray) = (1 until s.size).map { key(s[it - 1], s[it]) }.toSet()
    fun isSewn(s: IntArray, e: IntArray) = key(e[0], e[1]) in sewn(s)
    override fun step(s: IntArray, m: Int): IntArray? = if (m !in knots) null else if (s.isEmpty()) intArrayOf(m) else if (s.size == 1 && m == s[0]) null else if (s.size >= 2 && m == s[s.size - 2] ) s.copyOf(s.size - 1)
        else if (key(s.last(), m) in set && key(s.last(), m) !in sewn(s)) s + m else if (s.size == 1) intArrayOf(m) else null
    override fun done(s: IntArray) = s.size == edges.size + 1
    override fun rest(s: IntArray): List<Int>? {
        if (s.isEmpty()) return way
        val out = ArrayList<Int>(); var cur = s
        while (true) { var tries = 0; val left = (set - sewn(cur)).toHashSet(); val path = ArrayList<Int>()
            fun go(at: Int, before: Int): Boolean { if (left.isEmpty()) return true; if (tries++ > 20000) return false
                for (e in left.toList()) { val b = if (e / 100 == at) e % 100 else if (e % 100 == at) e / 100 else continue; if (b == before && left.size > 0 && path.isEmpty()) continue; left.remove(e); path.add(b); if (go(b, at)) return true; path.removeAt(path.size - 1); left.add(e) }
                return false }
            if (go(cur.last(), if (cur.size > 1) cur[cur.size - 2] else -1)) return out + path
            if (cur.size == 1) return out + way
            out.add(cur[cur.size - 2]); cur = cur.copyOf(cur.size - 1) } }
    companion object { fun make(k: Int): NetsLand = Lands.first(LevelType.NETS, k) { rng -> val w = if (k == 0) 3 else 4; val h = intArrayOf(3, 4, 5)[k]; val want = intArrayOf(9, 15, 23)[k]
        val path = arrayListOf(rng.int(w * h)); val used = HashSet<Int>()
        while (used.size < want) { val a = path.last(); val to = (0 until w * h).filter { b -> b != a && kotlin.math.abs(b % w - a % w) <= 1 && kotlin.math.abs(b / w - a / w) <= 1 && (minOf(a, b) * 100 + maxOf(a, b)) !in used && (path.size < 2 || b != path[path.size - 2]) &&
                // two threads must not cross between knots
                (b % w == a % w || b / w == a / w || (b / w * w + a % w).let { p -> (a / w * w + b % w).let { q -> minOf(p, q) * 100 + maxOf(p, q) } } !in used) }
            if (to.isEmpty()) return@first null; val b = to[rng.int(to.size)]; used.add(minOf(a, b) * 100 + maxOf(a, b)); path.add(b) }
        if (path.toSet().size < w * h - 1) return@first null
        // the thread cannot start just anywhere
        val deg = IntArray(w * h); for (e in used) { deg[e / 100]++; deg[e % 100]++ }; if (k > 0 && deg.count { it % 2 == 1 } != 2) return@first null
        NetsLand(w, h, used.sorted().map { intArrayOf(it / 100, it % 100) }, path, want + 1 + intArrayOf(8, 8, 10)[k]) } }
}

/** Yemen. Mud towers of 1 to n floors, every height once in each street; the number at the edge tells how many towers are seen from there (0: not told). `see`: top, right, bottom, left. */
class ShibamLand(val n: Int, val see: Array<IntArray>, answer: IntArray, given: BooleanArray, budget: Int) : SetLand(answer, given, budget) {
    companion object {
        private fun seen(l: List<Int>): Int { var t = 0; var c = 0; for (x in l) if (x > t) { t = x; c++ }; return c }
        private fun line(n: Int, a: IntArray, side: Int, i: Int): List<Int> = (0 until n).map { j -> when (side) { 0 -> a[j * n + i]; 1 -> a[i * n + n - 1 - j]; 2 -> a[(n - 1 - j) * n + i]; else -> a[i * n + j] } }
        fun make(k: Int): ShibamLand = Lands.first(LevelType.SHIBAM, k) { rng -> val n = if (k < 2) 4 else 5
            val a = latin(n, rng) ?: return@first null; val see = Array(4) { d -> IntArray(n) { seen(line(n, a, d, it)) } }
            val given = BooleanArray(n * n) { true }
            fun count(): Int { val c = IntArray(n * n) { if (given[it]) a[it] else 0 }; var found = 0; var steps = 0
                fun ok(p: Int): Boolean { val r = p / n; val q = p % n; for (j in 0 until n) { if (j != q && c[r * n + j] == c[p]) return false; if (j != r && c[j * n + q] == c[p]) return false }
                    for ((d, i) in listOf(0 to q, 1 to r, 2 to q, 3 to r)) { val l = line(n, c, d, i); if (see[d][i] > 0 && l.none { it == 0 } && seen(l) != see[d][i]) return false }; return true }
                fun go(p0: Int) { if (found > 1 || steps++ > 30000) { if (steps > 30000) found = 2; return }; var p = p0; while (p < n * n && c[p] > 0) p++; if (p == n * n) { found++; return }; for (v in 1..n) { c[p] = v; if (ok(p)) go(p + 1); c[p] = 0 } }
                go(0); return found }
            for (c in rng.shuffle((0 until n * n).toMutableList())) { if (given.count { !it } >= intArrayOf(7, 11, 16)[k]) break; given[c] = false; if (count() != 1) given[c] = true }
            if (given.count { !it } < intArrayOf(7, 11, 15)[k]) null else ShibamLand(n, see, a, given, 3) }
        fun latin(n: Int, rng: Rng): IntArray? { val a = IntArray(n * n); var steps = 0
            fun go(p: Int): Boolean { if (p == n * n) return true; if (steps++ > 5000) return false; for (v in rng.shuffle((1..n).toMutableList())) { if ((0 until p % n).any { a[p / n * n + it] == v } || (0 until p / n).any { a[it * n + p % n] == v }) continue; a[p] = v; if (go(p + 1)) return true; a[p] = 0 }; return false }
            return if (go(0)) a else null }
    }
}
