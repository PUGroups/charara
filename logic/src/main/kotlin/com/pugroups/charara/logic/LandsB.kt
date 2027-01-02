package com.pugroups.charara.logic

/** Morocco. The vats of the tanners: the dye in the corner vat spreads to those of its colour beside it. A move is the next dye. */
class VatsLand(val w: Int, val h: Int, val colors: Int, override val start: IntArray, override val way: List<Int>, override val budget: Int) : Land() {
    /** The vats that the dye of the corner has reached. */
    fun pool(s: IntArray): BooleanArray { val on = BooleanArray(s.size); val q = ArrayDeque<Int>(); q.add(0); on[0] = true
        while (q.isNotEmpty()) { val c = q.removeFirst(); for ((dx, dy) in AROUND) { val x = c % w + dx; val y = c / w + dy; if (x !in 0 until w || y !in 0 until h) continue; val t = y * w + x; if (!on[t] && s[t] == s[c]) { on[t] = true; q.add(t) } } }
        return on }
    override fun step(s: IntArray, m: Int): IntArray? { if (m !in 0 until colors || m == s[0]) return null; val p = pool(s); return IntArray(s.size) { if (p[it]) m else s[it] } }
    override fun done(s: IntArray) = s.all { it == s[0] }
    override fun rest(s: IntArray): List<Int> { val out = ArrayList<Int>(); var cur = s
        // the dye that reaches most within two moves, or takes away a colour
        while (!done(cur)) { var best = -1; var top = -1.0
            for (m in 0 until colors) { val a = step(cur, m) ?: continue; var v = pool(a).count { it } * 1.0 + 9 * (colors - a.toSet().size); v += (0 until colors).maxOf { n -> step(a, n)?.let { b -> pool(b).count { it } } ?: 0 } * 0.9; if (v > top) { top = v; best = m } }
            out.add(best); cur = step(cur, best)!! }
        return out }
    companion object { val AROUND = listOf(0 to -1, 1 to 0, 0 to 1, -1 to 0)
        fun make(k: Int): VatsLand = Lands.first(LevelType.VATS, k) { rng -> val w = intArrayOf(6, 7, 8)[k]; val h = intArrayOf(7, 9, 11)[k]; val c = intArrayOf(4, 5, 6)[k]
            val s = IntArray(w * h) { rng.int(c) }; val l = VatsLand(w, h, c, s, emptyList(), 0); val r = l.rest(s); VatsLand(w, h, c, s, r, r.size + intArrayOf(4, 3, 2)[k]) } }
}

/** Tunisia. Domes blue or white: touching one turns it and its neighbours over; all shall be blue. */
class DomesLand(val w: Int, val h: Int, override val start: IntArray, override val way: List<Int>, override val budget: Int) : Land() {
    fun turned(m: Int) = listOf(m) + VatsLand.AROUND.mapNotNull { (dx, dy) -> val x = m % w + dx; val y = m / w + dy; if (x in 0 until w && y in 0 until h) y * w + x else null }
    override fun step(s: IntArray, m: Int): IntArray? = if (m !in s.indices) null else s.copyOf().also { for (c in turned(m)) it[c] = 1 - it[c] }
    override fun done(s: IntArray) = s.all { it == 1 }
    /** The fewest touches: each choice for the first row settles all the others. */
    override fun rest(s: IntArray): List<Int>? { var best: List<Int>? = null
        for (first in 0 until (1 shl w)) { val c = s.copyOf(); val out = ArrayList<Int>(); fun touch(m: Int) { out.add(m); for (q in turned(m)) c[q] = 1 - c[q] }
            for (x in 0 until w) if (first shr x and 1 == 1) touch(x); for (y in 1 until h) for (x in 0 until w) if (c[(y - 1) * w + x] == 0) touch(y * w + x)
            if (c.all { it == 1 } && (best == null || out.size < best.size)) best = out }
        return best }
    companion object { fun make(k: Int): DomesLand = Lands.first(LevelType.DOMES, k) { rng -> val w = intArrayOf(3, 4, 5)[k]; val h = intArrayOf(3, 4, 5)[k]; val n = intArrayOf(3, 4, 7)[k]
        val blank = DomesLand(w, h, IntArray(w * h) { 1 }, emptyList(), 0); var s = blank.start; for (m in rng.shuffle((0 until w * h).toMutableList()).take(n)) s = blank.step(s, m)!!
        val r = blank.rest(s); if (r == null || r.size < n) null else DomesLand(w, h, s, r, r.size + intArrayOf(4, 4, 5)[k]) } }
}

/** Libya. Roofed lanes of Ghadames on slabs that slide into the one gap: lead the light from the gate to the square. A slab holds the sides it opens to (bits up 1, right 2, down 4, left 8), 0 is the gap, 16 is a wall without a lane. */
class LanesLand(val n: Int, val gate: Int, val out: Int, override val start: IntArray, override val way: List<Int>, override val budget: Int) : Land() {
    /** The slabs the light goes over, from the gate in the left of row `gate`; the last is -1 when it has come out on the right of row `out`. */
    fun light(s: IntArray): List<Int> { val r = ArrayList<Int>(); var c = gate * n; var from = 8
        while (r.size < n * n) { val a = s[c]; if (a == 16 || a and from == 0) return r; r.add(c); val to = a and from.inv() and 15; if (to == 0) return r
            val x = c % n; val y = c / n
            if (to == 2 && x == n - 1) { if (y == out) r.add(-1); return r }
            val nx = x + (if (to == 2) 1 else if (to == 8) -1 else 0); val ny = y + (if (to == 4) 1 else if (to == 1) -1 else 0); if (nx !in 0 until n || ny !in 0 until n) return r
            c = ny * n + nx; from = when (to) { 1 -> 4; 2 -> 8; 4 -> 1; else -> 2 } }
        return r }
    override fun step(s: IntArray, m: Int): IntArray? { val g = s.indexOf(0); if (m !in s.indices || kotlin.math.abs(m % n - g % n) + kotlin.math.abs(m / n - g / n) != 1) return null; return s.copyOf().also { it[g] = it[m]; it[m] = 0 } }
    override fun done(s: IntArray) = light(s).lastOrNull() == -1
    override fun moves(s: IntArray): List<Int> { val g = s.indexOf(0); return listOf(g - n, g + 1, g + n, g - 1).filter { it in s.indices && step(s, it) != null } }
    override fun undo(m: Int): List<Int>? = null
    companion object { fun make(k: Int): LanesLand = Lands.first(LevelType.LANES, k) { rng -> val n = 3 + (if (k == 2) 1 else 0); val gate = rng.int(n); val out = rng.int(n)
        // a lane from the gate to the way out
        val lane = ArrayList<Int>(); var at = gate * n; lane.add(at); var guard = 0
        while (guard++ < 60) { if (at % n == n - 1 && at / n == out) break; val to = VatsLand.AROUND.mapNotNull { (dx, dy) -> val x = at % n + dx; val y = at / n + dy; if (x in 0 until n && y in 0 until n && y * n + x !in lane) y * n + x else null }; if (to.isEmpty()) return@first null; at = to[rng.int(to.size)]; lane.add(at) }
        if (lane.last() != out * n + n - 1 || lane.size !in intArrayOf(3, 5, 6)[k]..intArrayOf(5, 7, 9)[k]) return@first null
        val s = IntArray(n * n) { if (rng.int(3) == 0) 16 else intArrayOf(5, 10, 3, 6, 12, 9)[rng.int(6)] }
        fun side(a: Int, b: Int): Int = when (b - a) { -n -> 1; 1 -> 2; n -> 4; else -> 8 }
        for (i in lane.indices) { s[lane[i]] = (if (i == 0) 8 else side(lane[i], lane[i - 1])) or (if (i == lane.size - 1) 2 else side(lane[i], lane[i + 1])) }
        val free = s.indices.filter { it !in lane }; if (free.isEmpty()) return@first null; s[free[rng.int(free.size)]] = 0
        var cur = s; val l0 = LanesLand(n, gate, out, s, emptyList(), 0); var before = -1
        repeat(intArrayOf(8, 24, 20)[k]) { val m = l0.moves(cur).filter { it != before }; val q = m[rng.int(m.size)]; before = cur.indexOf(0); cur = l0.step(cur, q)!! }
        val l = LanesLand(n, gate, out, cur, emptyList(), 0); val r = l.rest(cur); if (r == null || r.size !in intArrayOf(4, 8, 9)[k]..intArrayOf(7, 14, 15)[k]) null else LanesLand(n, gate, out, cur, r, r.size * 2 + 6) } }
}

/** Mauritania. The iron train goes cell by cell and grows with every wagon it fetches; it may not run into itself or a dune, fetches the wagons by number and then leaves. State: how many wagons it has, then the cells it lies on, its head first (-1: not yet). */
class TrainLand(val w: Int, val h: Int, val dune: BooleanArray, val cars: List<Int>, val from: Int, val exit: Int, override val way: List<Int>, override val budget: Int) : Land() {
    override val start = IntArray(cars.size + 2) { if (it == 1) from else if (it == 0) 0 else -1 }
    override fun step(s: IntArray, m: Int): IntArray? { if (m !in 0..3) return null; val (dx, dy) = VatsLand.AROUND[m]; val x = s[1] % w + dx; val y = s[1] / w + dy; if (x !in 0 until w || y !in 0 until h) return null
        val t = y * w + x; val got = s[0]; if (dune[t] || (t == exit && got < cars.size)) return null; val i = cars.indexOf(t); if (i > got) return null
        val grow = i == got; val len = got + 1; for (q in 1 until len) if (s[q] == t) return null; if (len > 1 && s[len] == t && grow) return null
        val r = s.copyOf(); val nl = if (grow) len + 1 else len; for (q in nl downTo 2) r[q] = s[q - 1]; r[1] = t; if (grow) r[0]++; return r }
    override fun done(s: IntArray) = s[1] == exit
    override fun moves(s: IntArray) = listOf(0, 1, 2, 3)
    companion object { fun make(k: Int): TrainLand = Lands.first(LevelType.TRAIN, k) { rng -> val w = intArrayOf(4, 5, 5)[k]; val h = intArrayOf(5, 6, 7)[k]; val n = intArrayOf(3, 5, 7)[k]
        val p = rng.shuffle((0 until w * h).toMutableList()); val cars = p.take(n); val from = p[n]; val exit = p.drop(n + 1).firstOrNull { it < w || it % w == 0 || it % w == w - 1 } ?: return@first null
        val dune = BooleanArray(w * h); for (c in p.drop(n + 1).filter { it != exit }.take(intArrayOf(3, 6, 8)[k])) dune[c] = true
        val r = TrainLand(w, h, dune, cars, from, exit, emptyList(), 0).let { it.rest(it.start) }; if (r == null || r.size < intArrayOf(9, 19, 28)[k]) null else TrainLand(w, h, dune, cars, from, exit, r, r.size + intArrayOf(8, 8, 8)[k]) } }
}

/** Lebanon. The drums of the columns of Baalbek on three stands, a wide one never on a narrow one: they must stand as the drawing shows. s[i]: on which stand drum i is, 0 the narrowest. Move: from * 3 + to. */
class DrumsLand(override val start: IntArray, val goal: IntArray, override val way: List<Int>, override val budget: Int) : Land() {
    fun top(s: IntArray, p: Int) = s.indices.firstOrNull { s[it] == p } ?: -1
    override fun step(s: IntArray, m: Int): IntArray? { if (m !in 0..8 || m / 3 == m % 3) return null; val d = top(s, m / 3); if (d < 0) return null; val t = top(s, m % 3); if (t in 0 until d) return null; return s.copyOf().also { it[d] = m % 3 } }
    override fun done(s: IntArray) = s.contentEquals(goal)
    override fun moves(s: IntArray) = (0..8).toList()
    companion object { fun make(k: Int): DrumsLand = Lands.first(LevelType.COLUMNS, k) { rng -> val n = 3 + k; val a = IntArray(n) { if (k == 2) 0 else rng.int(3) }; val b = IntArray(n) { if (k == 2) 2 else rng.int(3) }
        val r = DrumsLand(a, b, emptyList(), 0).let { it.rest(a) }; if (r == null || r.size < intArrayOf(5, 11, 31)[k]) null else DrumsLand(a, b, r, r.size + intArrayOf(5, 7, 10)[k]) } }
}

/** Jordan. Sand over the carved face of Petra. Brushing a field shows how many cracks are round it; a cracked field must not be brushed. Nothing has to be guessed. State: 1 brushed. */
class PetraLand(val w: Int, val h: Int, val crack: BooleanArray, val first: Int, override val way: List<Int>) : Land() {
    override val budget = 3
    override val strikes get() = true
    fun near(c: Int): List<Int> = (-1..1).flatMap { dy -> (-1..1).mapNotNull { dx -> val x = c % w + dx; val y = c / w + dy; if ((dx != 0 || dy != 0) && x in 0 until w && y in 0 until h) y * w + x else null } }
    fun count(c: Int) = near(c).count { crack[it] }
    override val start = open(IntArray(w * h), first)
    private fun open(s: IntArray, c: Int): IntArray { val r = s.copyOf(); val q = ArrayDeque<Int>(); q.add(c); r[c] = 1; while (q.isNotEmpty()) { val a = q.removeFirst(); if (count(a) == 0) for (b in near(a)) if (r[b] == 0) { r[b] = 1; q.add(b) } }; return r }
    override fun step(s: IntArray, m: Int): IntArray? = if (m !in s.indices || s[m] == 1 || crack[m]) null else open(s, m)
    override fun wrong(s: IntArray, m: Int) = m in s.indices && crack[m]
    override fun done(s: IntArray) = s.indices.all { s[it] == 1 || crack[it] }
    override fun rest(s: IntArray): List<Int> { val out = ArrayList<Int>(); var c = s; while (!done(c)) { val m = sure(c) ?: c.indices.first { c[it] == 0 && !crack[it] }; out.add(m); c = step(c, m)!! }; return out }
    /** A field that is surely whole, by thinking about one number or two. */
    fun sure(s: IntArray): Int? { val bad = BooleanArray(s.size); var more = true
        while (more) { more = false
            val facts = s.indices.filter { s[it] == 1 && count(it) > 0 }.map { c -> near(c).filter { s[it] == 0 && !bad[it] }.toSet() to count(c) - near(c).count { bad[it] } }.filter { it.first.isNotEmpty() }
            for ((a, n) in facts) { if (n == 0) return a.min(); if (n == a.size) { for (c in a) bad[c] = true; more = true } }
            if (!more) for ((a, n) in facts) for ((b, m) in facts) if (a.size < b.size && b.containsAll(a)) { val d = b - a; if (m == n) return d.min(); if (m - n == d.size && d.any { !bad[it] }) { for (c in d) bad[c] = true; more = true } } }
        return null }
    companion object { fun make(k: Int): PetraLand = Lands.first(LevelType.PETRA, k) { rng -> val w = intArrayOf(5, 6, 7)[k]; val h = intArrayOf(6, 8, 9)[k]; val first = (h / 2) * w + w / 2
        val crack = BooleanArray(w * h); val blank = PetraLand(w, h, crack, first, emptyList()); val ok = (0 until w * h).filter { it != first && it !in blank.near(first) }; for (c in rng.shuffle(ok.toMutableList()).take(intArrayOf(5, 9, 13)[k])) crack[c] = true
        val l = PetraLand(w, h, crack, first, emptyList()); var s = l.start; if (l.done(s)) return@first null; val way = ArrayList<Int>(); while (!l.done(s)) { val m = l.sure(s) ?: return@first null; way.add(m); s = l.step(s, m)!! }
        if (way.size < intArrayOf(5, 9, 14)[k]) null else PetraLand(w, h, crack, first, way) } }
}

/**
 * Kuwait. Spheres that look alike, one of them is heavier or lighter: find it with few weighings. State: for each sphere 0 on the table, 1 in the left pan, 2 in the right;
 * the sphere that was named + 1; the weighings so far. A move below 100 names a sphere, 100 and more is a weighing.
 */
class SpheresLand(val n: Int, val odd: Int, val heavy: Boolean, val known: Boolean, override val budget: Int) : Land() {
    override val start = IntArray(n + 1 + LOG) { if (it > n) -1 else 0 }
    fun pans(m: Int): IntArray { var q = m - 100; return IntArray(n) { val d = q % 3; q /= 3; d } }
    override fun step(s: IntArray, m: Int): IntArray? { if (m in 0 until n) return s.copyOf().also { it[n] = m + 1 }; if (m < 100) return null
        val p = pans(m); val at = (n + 1 until s.size).firstOrNull { s[it] < 0 } ?: return null; if (p.count { it == 1 } != p.count { it == 2 } || p.none { it == 1 }) return null
        return s.copyOf().also { p.copyInto(it); it[at] = m } }
    /** -1: the left pan goes down, 1: the right one, 0: they are even. */
    fun lean(pan: IntArray): Int = when (pan[odd]) { 1 -> if (heavy) -1 else 1; 2 -> if (heavy) 1 else -1; else -> 0 }
    fun code(pan: IntArray): Int { var q = 0; for (i in n - 1 downTo 0) q = q * 3 + pan[i]; return 100 + q }
    override fun done(s: IntArray) = s[n] == odd + 1
    override val way: List<Int> = listOf(odd)
    override fun rest(s: IntArray) = listOf(odd)
    companion object { const val LOG = 5
        fun make(k: Int): SpheresLand = Lands.first(LevelType.SPHERES, k) { rng -> val n = intArrayOf(6, 9, 8)[k]; SpheresLand(n, rng.int(n), rng.int(2) == 0, k < 2, intArrayOf(4, 4, 5)[k]) } }
}
