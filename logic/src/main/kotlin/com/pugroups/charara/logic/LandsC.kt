package com.pugroups.charara.logic

/** Bahrain. A basket dives for pearls and has to be up again before the air is out. State: where it is, the air left, which pearls it has (bits). Row 0 is the surface, where the air is fresh again. */
class PearlsLand(val w: Int, val h: Int, val rock: BooleanArray, val pearls: List<Int>, val air: Int, val from: Int, override val way: List<Int>, override val budget: Int) : Land() {
    override val start = intArrayOf(from, air, 0)
    /** How many steps it is up to the surface from each field. */
    val up = IntArray(w * h) { 99 }.also { d -> val q = ArrayDeque<Int>(); for (x in 0 until w) { d[x] = 0; q.add(x) }; while (q.isNotEmpty()) { val c = q.removeFirst(); for ((dx, dy) in VatsLand.AROUND) { val x = c % w + dx; val y = c / w + dy; if (x in 0 until w && y in 0 until h) { val t = y * w + x; if (!rock[t] && d[t] == 99) { d[t] = d[c] + 1; q.add(t) } } } } }
    override fun step(s: IntArray, m: Int): IntArray? { if (m !in 0..3) return null; val (dx, dy) = VatsLand.AROUND[m]; val x = s[0] % w + dx; val y = s[0] / w + dy; if (x !in 0 until w || y !in 0 until h) return null
        val t = y * w + x; if (rock[t] || s[1] - 1 < up[t]) return null; val i = pearls.indexOf(t); return intArrayOf(t, if (y == 0) air else s[1] - 1, if (i >= 0) s[2] or (1 shl i) else s[2]) }
    override fun done(s: IntArray) = s[2] == (1 shl pearls.size) - 1 && s[0] < w
    override fun moves(s: IntArray) = listOf(0, 1, 2, 3)
    override fun rest(s: IntArray) = search(s, 40000)
    companion object { fun make(k: Int): PearlsLand = Lands.first(LevelType.PEARLS, k) { rng -> val w = intArrayOf(5, 6, 6)[k]; val h = intArrayOf(6, 7, 9)[k]; val n = intArrayOf(3, 4, 6)[k]; val air = intArrayOf(12, 14, 18)[k]
        val rock = BooleanArray(w * h) { it >= w && rng.int(100) < 20 }; val free = rng.shuffle((w * 2 until w * h).filter { !rock[it] }.toMutableList()); if (free.size < n) return@first null
        val l = PearlsLand(w, h, rock, free.take(n), air, rng.int(w), emptyList(), 0); if (l.pearls.any { l.up[it] * 2 > air }) return@first null
        val r = l.rest(l.start); if (r == null || r.size < intArrayOf(14, 24, 38)[k]) null else PearlsLand(w, h, rock, l.pearls, air, l.from, r, r.size + intArrayOf(8, 8, 8)[k]) } }
}

/** Oman. Water let into the falaj meets gates; each sends it to its side and then tips over to the other. Every basin gets exactly its share. State: the gates (0 left, 1 right), then what is in the basins. Row r has tops + r gates. */
class FalajLand(val tops: Int, val rows: Int, val share: IntArray, override val start: IntArray, override val way: List<Int>, override val budget: Int) : Land() {
    val gates = (0 until rows).sumOf { tops + it }
    fun gate(r: Int, x: Int): Int { var a = 0; for (q in 0 until r) a += tops + q; return a + x }
    /** The gates the water passes, and the basin it ends in. */
    fun course(s: IntArray, top: Int): Pair<List<Int>, Int> { var x = top; val out = ArrayList<Int>(); for (r in 0 until rows) { val g = gate(r, x); out.add(g); x += s[g] }; return out to x }
    override fun step(s: IntArray, m: Int): IntArray? { if (m !in 0 until tops) return null; val (g, b) = course(s, m); if (share.isNotEmpty() && s[gates + b] >= share[b]) return null; val r = s.copyOf(); for (q in g) r[q] = 1 - r[q]; r[gates + b]++; return r }
    override fun done(s: IntArray) = share.indices.all { s[gates + it] == share[it] }
    override fun moves(s: IntArray) = (0 until tops).toList()
    companion object { fun make(k: Int): FalajLand = Lands.first(LevelType.FALAJ, k) { rng -> val tops = intArrayOf(2, 2, 3)[k]; val rows = intArrayOf(2, 3, 3)[k]; val n = intArrayOf(5, 7, 9)[k]; val b = tops + rows
        val l = FalajLand(tops, rows, IntArray(0), IntArray(0), emptyList(), 0); val st = IntArray(l.gates + b) { if (it < l.gates) rng.int(2) else 0 }; var s = st; val way = ArrayList<Int>(); repeat(n) { val m = rng.int(tops); way.add(m); s = l.step(s, m)!! }
        val share = IntArray(b) { s[l.gates + it] }
        // most ways of letting it in must fail
        val t = FalajLand(tops, rows, share, st, way, n + 2); var bad = 0; repeat(40) { var c = st; var ok = true; for (q in 0 until n) { val m = t.moves(c).filter { t.step(c, it) != null }; if (m.isEmpty()) { ok = false; break }; c = t.step(c, m[rng.int(m.size)])!! }; if (!ok) bad++ }
        if (bad < intArrayOf(12, 22, 26)[k]) null else t } }
}

/** Somalia. A sack of incense on the left pan, and weights that may go on either side. State: for each weight 0 on the table, 1 left, 2 right. Move: weight * 3 + place. */
class IncenseLand(val weights: IntArray, val sack: Int, override val way: List<Int>, override val budget: Int) : Land() {
    override val start = IntArray(weights.size)
    /** What the left pan is heavier by. */
    fun lean(s: IntArray) = sack + s.indices.sumOf { if (s[it] == 1) weights[it] else if (s[it] == 2) -weights[it] else 0 }
    override fun step(s: IntArray, m: Int): IntArray? = if (m !in 0 until weights.size * 3 || s[m / 3] == m % 3) null else s.copyOf().also { it[m / 3] = m % 3 }
    override fun done(s: IntArray) = lean(s) == 0
    override fun moves(s: IntArray) = (0 until weights.size * 3).toList()
    companion object { fun make(k: Int): IncenseLand = Lands.first(LevelType.INCENSE, k) { rng -> val w = IntArray(4 + k) { 1 + rng.int(intArrayOf(9, 14, 20)[k]) }.also { it.sort() }; if (w.toSet().size < w.size) return@first null; val x = 3 + rng.int(w.sum() / 2)
        val r = IncenseLand(w, x, emptyList(), 0).let { it.rest(it.start) }; if (r == null || r.size != 2 + k || r.none { it % 3 == 1 }) null else IncenseLand(w, x, r, r.size + intArrayOf(7, 8, 8)[k]) } }
}

/** Djibouti. Salt crystals slide over the lake; two alike grow into one of the next size. State: 16 fields (0 empty, else the size), then the number of moves, from which follows where the next crystal forms. */
class SaltLand(val goal: Int, val seed: Int, override val start: IntArray, override val way: List<Int>, override val budget: Int) : Land() {
    /** The four fields of line i towards side m, the one at the side first. */
    private fun line(m: Int, i: Int) = IntArray(4) { j -> when (m) { 0 -> j * 4 + i; 2 -> (3 - j) * 4 + i; 3 -> i * 4 + j; else -> i * 4 + 3 - j } }
    /** Where each crystal goes when all slide to side m. */
    fun slide(s: IntArray, m: Int): Pair<IntArray, IntArray> { val r = IntArray(17); val to = IntArray(16) { it }
        for (i in 0 until 4) { val l = line(m, i); var at = 0; var last = 0; for (c in l) { if (s[c] == 0) continue; if (last == s[c]) { r[l[at - 1]] = s[c] + 1; to[c] = l[at - 1]; last = 0 } else { r[l[at]] = s[c]; to[c] = l[at]; last = s[c]; at++ } } }
        r[16] = s[16] + 1; return r to to }
    override fun step(s: IntArray, m: Int): IntArray? { if (m !in 0..3) return null; val r = slide(s, m).first; if ((0 until 16).all { r[it] == s[it] }) return null; return grow(r, seed) }
    override fun done(s: IntArray) = (0 until 16).any { s[it] >= goal }
    private fun worth(s: IntArray): Double { var v = 0.0; for (i in 0 until 16) { if (s[i] == 0) v += 2.2; for (d in intArrayOf(1, 4)) { if (d == 1 && i % 4 == 3 || d == 4 && i > 11) continue; val a = s[i]; val b = s[i + d]; if (a > 0 && b > 0) v -= kotlin.math.abs(a - b) * 0.5; if (a > 0 && a == b) v += 0.8 } }
        v += SNAKE.indices.sumOf { s[SNAKE[it]] * (16 - it) * 0.035 }; return v }
    override fun rest(s: IntArray): List<Int>? { var cur = s; val out = ArrayList<Int>()
        fun look(a: IntArray, d: Int): Double { if (done(a)) return 1000.0 + d; if (d == 0) return worth(a); var b = -500.0; for (m in 0..3) { val n = step(a, m) ?: continue; val v = look(n, d - 1); if (v > b) b = v }; return b }
        while (!done(cur)) { if (out.size > 200) return null; var best = -1; var top = -400.0; for (m in 0..3) { val n = step(cur, m) ?: continue; val v = look(n, 3); if (v > top) { top = v; best = m } }; if (best < 0) return null; out.add(best); cur = step(cur, best)!! }
        return out }
    companion object { private val SNAKE = intArrayOf(0, 1, 2, 3, 7, 6, 5, 4, 8, 9, 10, 11, 15, 14, 13, 12)
        fun grow(r: IntArray, seed: Int): IntArray { val free = (0 until 16).filter { r[it] == 0 }; if (free.isNotEmpty()) { val g = Rng(seed + r[16] * 131); r[free[g.int(free.size)]] = if (g.int(8) == 0) 2 else 1 }; return r }
        fun make(k: Int): SaltLand = Lands.first(LevelType.SALT, k) { rng -> val goal = intArrayOf(5, 6, 7)[k]; val seed = rng.int(100000); var s = IntArray(17); s = grow(s, seed); s[16] = 1; s = grow(s, seed); val l = SaltLand(goal, seed, s, emptyList(), 0); val r = l.rest(s) ?: return@first null; SaltLand(goal, seed, s, r, r.size * 3 / 2 + 4) } }
}

/** The Comoros. A hidden scent of some oils in order; every trial tells how many are right and in place, and how many belong to it but stand elsewhere. A move is a trial: its oils in base `oils`. State: the trials. */
class PerfumeLand(val size: Int, val oils: Int, val secret: Int, override val budget: Int) : Land() {
    override val start = IntArray(budget) { -1 }
    fun parts(m: Int): IntArray { var q = m; return IntArray(size) { val d = q % oils; q /= oils; d } }
    fun code(p: IntArray): Int { var q = 0; for (i in size - 1 downTo 0) q = q * oils + p[i]; return q }
    /** In place, and elsewhere. */
    fun answer(m: Int, to: Int = secret): Pair<Int, Int> { val a = parts(m); val b = parts(to); val at = a.indices.count { a[it] == b[it] }; val all = (0 until oils).sumOf { o -> minOf(a.count { it == o }, b.count { it == o }) }; return at to all - at }
    private val many: Int get() { var q = 1; repeat(size) { q *= oils }; return q }
    override fun step(s: IntArray, m: Int): IntArray? { val at = s.indexOf(-1); return if (m !in 0 until many || at < 0) null else s.copyOf().also { it[at] = m } }
    override fun done(s: IntArray) = secret in s
    override val way: List<Int> = listOf(secret)
    override fun rest(s: IntArray) = listOf(secret)
    companion object { fun make(k: Int): PerfumeLand = Lands.first(LevelType.PERFUME, k) { rng -> val size = intArrayOf(3, 4, 4)[k]; val oils = intArrayOf(4, 5, 6)[k]; val l = PerfumeLand(size, oils, 0, intArrayOf(6, 7, 7)[k]); val p = IntArray(size) { rng.int(oils) }; if (p.toSet().size < size - 1) null else PerfumeLand(size, oils, l.code(p), l.budget) } }
}

/** Uzbekistan. Tiles of Samarkand: in every row and every column each colour and each star comes once, and no tile comes twice. A value is colour * n + star. */
class MosaicLand(val n: Int, answer: IntArray, given: BooleanArray, budget: Int) : SetLand(answer, given, budget) {
    fun pile(s: IntArray) = (0 until n * n).filter { it !in s }
    companion object { fun make(k: Int): MosaicLand = Lands.first(LevelType.MOSAIC, k) { rng -> val n = if (k == 0) 3 else 4; val a = IntArray(n * n) { -1 }; var steps = 0
        fun fits(c: IntArray, p: Int, v: Int): Boolean { for (i in c.indices) { if (i == p || c[i] < 0) continue; if (c[i] == v) return false; if ((i / n == p / n || i % n == p % n) && (c[i] / n == v / n || c[i] % n == v % n)) return false }; return true }
        fun fill(p: Int): Boolean { if (p == n * n) return true; if (steps++ > 4000) return false; for (v in rng.shuffle((0 until n * n).toMutableList())) if (fits(a, p, v)) { a[p] = v; if (fill(p + 1)) return true; a[p] = -1 }; return false }
        if (!fill(0)) return@first null; val given = BooleanArray(n * n) { true }; val want = intArrayOf(5, 8, 11)[k]
        fun count(): Int { val c = IntArray(n * n) { if (given[it]) a[it] else -1 }; var f = 0; fun go() { if (f > 1) return; val p = c.indices.filter { c[it] < 0 }.minByOrNull { q -> (0 until n * n).count { fits(c, q, it) } } ?: run { f++; return }; for (v in 0 until n * n) if (fits(c, p, v)) { c[p] = v; go(); c[p] = -1 } }; go(); return f }
        for (p in rng.shuffle((0 until n * n).toMutableList())) { if (given.count { !it } >= want) break; given[p] = false; if (count() != 1) given[p] = true }
        if (given.count { !it } < want) null else MosaicLand(n, a, given, 3) } }
}

/** Pakistan. Painted trucks stand in each other's way in a yard of six by six; the first has to drive out on the right. State: how far each has gone along its line. Move: truck * 16 + 8 + how far. */
class TrucksLand(val cars: List<Car>, override val way: List<Int>, override val budget: Int) : Land() {
    /** `line`: its row, or its column when it stands upright. */
    class Car(val along: Boolean, val line: Int, val at: Int, val len: Int)
    override val start = IntArray(cars.size) { cars[it].at }
    fun taken(s: IntArray, but: Int): BooleanArray { val b = BooleanArray(36); for (i in cars.indices) if (i != but) for (q in 0 until cars[i].len) b[if (cars[i].along) cars[i].line * 6 + s[i] + q else (s[i] + q) * 6 + cars[i].line] = true; return b }
    /** How far truck i can go to the one side and to the other. */
    fun reach(s: IntArray, i: Int): IntRange { val b = taken(s, i); val c = cars[i]; fun free(p: Int) = p in 0..5 && !b[if (c.along) c.line * 6 + p else p * 6 + c.line]
        var lo = 0; while (free(s[i] + lo - 1)) lo--; var hi = 0; while (free(s[i] + c.len + hi)) hi++; return lo..hi }
    override fun step(s: IntArray, m: Int): IntArray? { val i = m / 16; val d = m % 16 - 8; if (i !in cars.indices || d == 0 || d !in reach(s, i)) return null; return s.copyOf().also { it[i] += d } }
    override fun done(s: IntArray) = s[0] + cars[0].len == 6
    override fun moves(s: IntArray) = cars.indices.flatMap { i -> reach(s, i).filter { it != 0 }.map { i * 16 + 8 + it } }
    companion object { fun make(k: Int): TrucksLand = Lands.first(LevelType.TRUCKS, k) { rng -> val cars = arrayListOf(Car(true, 2, rng.int(2), 2)); val want = intArrayOf(6, 9, 11)[k]; var tries = 0
        while (cars.size < want && tries++ < 200) { val along = rng.int(2) == 0; val len = if (rng.int(3) == 0) 3 else 2; val line = rng.int(6); if (along && line == 2) continue; val c = Car(along, line, rng.int(7 - len), len); val b = TrucksLand(cars, emptyList(), 0).let { it.taken(it.start, -1) }; if ((0 until len).any { b[if (along) line * 6 + c.at + it else (c.at + it) * 6 + line] }) continue; cars.add(c) }
        val l = TrucksLand(cars, emptyList(), 0); val r = l.search(l.start, 9000); if (r == null || r.size < intArrayOf(5, 9, 14)[k]) null else TrucksLand(cars, r, r.size + intArrayOf(6, 8, 10)[k]) } }
}

/** Indonesia. Water flows over every terrace once, from the spring (1) past the numbered stones in their order. State: the terraces in the order in which they were watered; the one before the last takes a step back. */
class TerracesLand(val w: Int, val h: Int, val stone: IntArray, override val way: List<Int>, override val budget: Int) : Land() {
    override val start = intArrayOf(stone.indexOf(1))
    override fun step(s: IntArray, m: Int): IntArray? { if (m !in 0 until w * h) return null; if (s.size > 1 && m == s[s.size - 2]) return s.copyOf(s.size - 1); val a = s.last(); if (m in s || kotlin.math.abs(m % w - a % w) + kotlin.math.abs(m / w - a / w) != 1) return null
        if (stone[m] > 0 && stone[m] != s.maxOf { stone[it] } + 1) return null; return s + m }
    override fun done(s: IntArray) = s.size == w * h && stone[s.last()] == stone.max()
    override fun rest(s: IntArray): List<Int> { val full = start.toList() + way; var n = 0; while (n < s.size && n < full.size && s[n] == full[n]) n++; return (s.size - 2 downTo n - 1).map { s[it] } + full.drop(n) }
    companion object { fun make(k: Int): TerracesLand = Lands.first(LevelType.TERRACES, k) { rng -> val w = intArrayOf(4, 5, 6)[k]; val h = intArrayOf(5, 6, 7)[k]; val n = w * h; val p = ArrayList<Int>(); for (y in 0 until h) for (x in 0 until w) p.add(y * w + (if (y % 2 == 0) x else w - 1 - x))
        // the plain zigzag is stirred: an end bites into the middle and the part behind it turns round
        repeat(400) { if (rng.int(2) == 0) p.reverse(); val e = p.last(); val near = VatsLand.AROUND.mapNotNull { (dx, dy) -> val x = e % w + dx; val y = e / w + dy; if (x in 0 until w && y in 0 until h) y * w + x else null }.filter { it != p[n - 2] }; val at = p.indexOf(near[rng.int(near.size)]); p.subList(at + 1, n).reverse() }
        val stones = intArrayOf(5, 6, 8)[k]; val stone = IntArray(n); for (i in 0 until stones) stone[p[if (i == stones - 1) n - 1 else i * (n - 1) / (stones - 1)]] = i + 1
        TerracesLand(w, h, stone, p.drop(1), n - 1 + intArrayOf(10, 14, 18)[k]) } }
}

/** Mali. Goods are ferried over the Niger; some must not be left together on a bank without the boat. State: the bank of each (0 here, 1 there), then the boat. A move is what is taken, as bits. */
class FerryLand(val n: Int, val room: Int, val foes: List<Pair<Int, Int>>, override val way: List<Int>, override val budget: Int) : Land() {
    override val start = IntArray(n + 1)
    override fun step(s: IntArray, m: Int): IntArray? { if (m !in 0 until (1 shl n) || Integer.bitCount(m) > room) return null; val side = s[n]; if ((0 until n).any { m shr it and 1 == 1 && s[it] != side }) return null
        val r = IntArray(n + 1) { if (it == n || m shr it and 1 == 1) 1 - side else s[it] }; return if (foes.any { (a, b) -> r[a] == side && r[b] == side }) null else r }
    override fun done(s: IntArray) = (0 until n).all { s[it] == 1 }
    override fun moves(s: IntArray) = (0 until (1 shl n)).filter { Integer.bitCount(it) <= room }
    companion object { fun make(k: Int): FerryLand = Lands.first(LevelType.FERRY, k) { rng -> val n = intArrayOf(3, 4, 6)[k]; val room = intArrayOf(1, 2, 2)[k]; val all = (0 until n).flatMap { a -> (a + 1 until n).map { a to it } }; val f = rng.shuffle(all.toMutableList()).take(intArrayOf(2, 4, 6)[k])
        val r = FerryLand(n, room, f, emptyList(), 0).let { it.rest(it.start) }; if (r == null || r.size < intArrayOf(7, 5, 9)[k]) null else FerryLand(n, room, f, r, r.size + intArrayOf(5, 5, 6)[k]) } }
}

/** Palestine. A millstone of two cubes tips over the floor of the olive press and must stand upright in the hollow. State: column, row, and how it lies (0 upright, 1 along the row, 2 along the column; then the field is its left or upper one). */
class MillLand(val w: Int, val h: Int, val floor: BooleanArray, val from: Int, val goal: Int, override val way: List<Int>, override val budget: Int) : Land() {
    override val start = intArrayOf(from % w, from / w, 0)
    private fun on(x: Int, y: Int) = x in 0 until w && y in 0 until h && floor[y * w + x]
    override fun step(s: IntArray, m: Int): IntArray? { val (x, y, o) = s; val r = when (m) { 0 -> if (o == 0) intArrayOf(x, y - 2, 2) else if (o == 1) intArrayOf(x, y - 1, 1) else intArrayOf(x, y - 1, 0); 2 -> if (o == 0) intArrayOf(x, y + 1, 2) else if (o == 1) intArrayOf(x, y + 1, 1) else intArrayOf(x, y + 2, 0)
            1 -> if (o == 0) intArrayOf(x + 1, y, 1) else if (o == 1) intArrayOf(x + 2, y, 0) else intArrayOf(x + 1, y, 2); 3 -> if (o == 0) intArrayOf(x - 2, y, 1) else if (o == 1) intArrayOf(x - 1, y, 0) else intArrayOf(x - 1, y, 2); else -> return null }
        return if (on(r[0], r[1]) && (r[2] != 1 || on(r[0] + 1, r[1])) && (r[2] != 2 || on(r[0], r[1] + 1))) r else null }
    override fun done(s: IntArray) = s[2] == 0 && s[1] * w + s[0] == goal
    override fun moves(s: IntArray) = listOf(0, 1, 2, 3)
    companion object { fun make(k: Int): MillLand = Lands.first(LevelType.MILL, k) { rng -> val w = intArrayOf(5, 6, 7)[k]; val h = intArrayOf(6, 8, 9)[k]; val f = BooleanArray(w * h) { rng.int(100) < intArrayOf(82, 74, 70)[k] }; val a = rng.int(w * h); val b = rng.int(w * h); f[a] = true; f[b] = true
        val l = MillLand(w, h, f, a, b, emptyList(), 0); val r = l.rest(l.start); if (r == null || r.size !in intArrayOf(7, 13, 20)[k]..intArrayOf(11, 20, 40)[k]) null else MillLand(w, h, f, a, b, r, r.size + intArrayOf(8, 8, 9)[k]) } }
}

/** Saudi Arabia. A palm grows beside every well (above, below, left or right of it); palms never touch, not even at a corner, and the numbers tell how many stand in each row and column. State: 1 where a palm was planted. */
class OasisLand(val n: Int, val well: BooleanArray, val palm: BooleanArray, override val budget: Int) : Land() {
    val rows = IntArray(n) { r -> (0 until n).count { palm[r * n + it] } }
    val cols = IntArray(n) { q -> (0 until n).count { palm[it * n + q] } }
    override val strikes get() = true
    override val start = IntArray(n * n)
    override val way = palm.indices.filter { palm[it] }
    override fun step(s: IntArray, m: Int): IntArray? = if (m in s.indices && palm[m] && s[m] == 0) s.copyOf().also { it[m] = 1 } else null
    override fun wrong(s: IntArray, m: Int) = m in s.indices && !palm[m] && !well[m]
    override fun done(s: IntArray) = way.all { s[it] == 1 }
    override fun rest(s: IntArray) = way.filter { s[it] == 0 }
    companion object { fun make(k: Int): OasisLand = Lands.first(LevelType.OASIS, k) { rng -> val n = 5 + k; val want = intArrayOf(5, 7, 10)[k]; val palm = BooleanArray(n * n); val well = BooleanArray(n * n)
        fun close(a: Int, b: Int) = kotlin.math.abs(a % n - b % n) <= 1 && kotlin.math.abs(a / n - b / n) <= 1
        for (c in rng.shuffle((0 until n * n).toMutableList())) { if (palm.count { it } == want) break; if (well[c] || palm.indices.any { palm[it] && close(it, c) }) continue; val b = beside(n, c).filter { !palm[it] && !well[it] }; if (b.isEmpty()) continue; palm[c] = true; well[b[rng.int(b.size)]] = true }
        if (palm.count { it } < want) return@first null; val l = OasisLand(n, well, palm, 3); val wells = well.indices.filter { well[it] }; var found = 0; var steps = 0; val put = ArrayList<Int>(); val seen = HashSet<Set<Int>>()
        fun go(i: Int) { if (found > 1 || steps++ > 60000) return; if (i == wells.size) { if ((0 until n).all { r -> put.count { it / n == r } == l.rows[r] && put.count { it % n == r } == l.cols[r] } && seen.add(put.toSet())) found++; return }
            for (c in beside(n, wells[i])) { if (well[c] || put.any { close(it, c) } || put.count { it / n == c / n } >= l.rows[c / n] || put.count { it % n == c % n } >= l.cols[c % n]) continue; put.add(c); go(i + 1); put.removeAt(put.size - 1) } }
        go(0); if (found != 1 || steps > 60000) null else l }
        private fun beside(n: Int, c: Int) = VatsLand.AROUND.mapNotNull { (dx, dy) -> val x = c % n + dx; val y = c / n + dy; if (x in 0 until n && y in 0 until n) y * n + x else null } }
}
