package com.pugroups.charara.logic

import kotlin.math.abs
import kotlin.math.hypot

/** The size of a bridge level: `gap` road pieces over the water, how high above (`up`) and how deep below (`down`) the road one may build, a rock in the water or not, the cart's weight, and spare beams. */
class BridgeCfg(val gap: Int, val up: Int, val down: Int, val rock: Boolean, val load: Int, val spare: Int, val tries: Int, val seed: Int) {
    companion object {
        val COUNT = GameBoards.BRIDGE.size
        fun of(ref: Int): BridgeCfg { val r = ref.coerceIn(0, COUNT - 1); return plan(GameBoards.hard(r), GameBoards.BRIDGE[r]) }

        /** `k` is how hard, 0 to 47. */
        fun plan(k: Int, seed: Int): BridgeCfg {
            val gap = if (k < 3) 2 else if (k < 9) 3 else if (k < 17) 4 else if (k < 27) 5 else if (k < 38) 6 else 7
            val below = k % 3 == 1
            return BridgeCfg(gap, if (below) 0 else if (gap < 6) 1 else 2, if (below) (if (gap < 6) 1 else 2) else 0, k % 4 == 3 && gap >= 4, (if (gap < 6) 16 - gap + k / 12 else if (gap == 6) 9 else 7) + k % 3, if (k < 6) 4 else if (k < 16) 3 else if (k < 32) 2 else 1, if (k < 24) 5 else 4, seed)
        }
    }
}

/** A joint at (x, y): x counts from the left bank, y upwards from the road. */
data class Joint(val x: Int, val y: Int)
/** A beam between two joints that are neighbours (also aslant); `a` is the one with the smaller x, or the lower one. */
data class Beam(val a: Joint, val b: Joint) { val long get() = hypot((a.x - b.x).toFloat(), (a.y - b.y).toFloat()) }

class BridgePuzzle(val cfg: BridgeCfg, val anchors: Set<Joint>, val solution: List<Beam>) {
    val beams = solution.size + cfg.spare
    /** The road lies there from the start. */
    val road = (0 until cfg.gap).map { Beam(Joint(it, 0), Joint(it + 1, 0)) }
}

/** What happens while the cart is at `at`: how strongly each beam is pressed or drawn (1: it breaks), and how far each joint gives way. */
class Strain(val at: Float, val stress: Map<Beam, Float>, val shift: Map<Joint, FloatArray>, val broken: Beam?, val falls: Boolean)

/** Beams are set between joints, and then the cart drives over: no beam may break, and nothing may sag away. */
class BridgeGame(val puzzle: BridgePuzzle) {
    val cfg = puzzle.cfg
    val beams = LinkedHashSet<Beam>()
    var tried = 0
        private set
    var won = false
        private set
    val left get() = cfg.tries - tried
    val spare get() = puzzle.beams - beams.size
    val lost get() = !won && left <= 0

    fun inside(j: Joint) = j.x in 0..cfg.gap && j.y in -cfg.down..cfg.up || j in puzzle.anchors
    fun can(b: Beam) = !won && spare > 0 && b !in beams && b !in puzzle.road && inside(b.a) && inside(b.b) && Bridges.near(b.a, b.b) && !(b.a in puzzle.anchors && b.b in puzzle.anchors)
    fun add(b: Beam): Boolean { if (!can(b)) return false; beams.add(b); return true }
    fun take(b: Beam) = !won && beams.remove(b)

    /** The cart sets off. Returns what happens on the way, up to the far bank or to the moment when it goes wrong. */
    fun drive(): List<Strain> { if (won || left <= 0) return emptyList(); tried++; val r = Bridges.ride(puzzle, beams); won = !r.last().falls; return r }

    /** Sets one more beam of the known way, and takes one away that does not belong to it when none is left. Returns it, or null. */
    fun help(): Beam? {
        val b = puzzle.solution.firstOrNull { it !in beams } ?: return null
        if (spare <= 0) beams.remove(beams.last { it !in puzzle.solution })
        beams.add(b)
        return b
    }
    fun keep(): Kept? = if (won || lost) null else mapOf("d" to tried + beams.size, "n" to tried, "b" to beams.flatMap { listOf(it.a.x, it.a.y, it.b.x, it.b.y) })
    fun good(k: Kept): Boolean = (k["n"] as Int) < cfg.tries
    fun resume(j: J) { beams.clear(); tried = j["n"].int; val l = j["b"].list.map { it.int }; for (i in 0 until l.size / 4) require(add(Bridges.beam(Joint(l[4 * i], l[4 * i + 1]), Joint(l[4 * i + 2], l[4 * i + 3])))); require(left > 0) }
}

object Bridges {
    /** So much force a beam holds; the road holds more. */
    private const val HOLD = 21f
    private const val STEPS = 6

    fun near(a: Joint, b: Joint) = a != b && abs(a.x - b.x) <= 1 && abs(a.y - b.y) <= 1
    fun beam(a: Joint, b: Joint) = if (a.x < b.x || (a.x == b.x && a.y < b.y)) Beam(a, b) else Beam(b, a)

    fun ride(p: BridgePuzzle, beams: Collection<Beam>): List<Strain> {
        val out = ArrayList<Strain>()
        for (i in 0..p.cfg.gap * STEPS) { val s = strain(p, beams, i / STEPS.toFloat()); out.add(s); if (s.falls) return out }
        return out
    }

    /** The forces in a frame of bars with the cart at `at`: the joints move until everything is in balance. */
    fun strain(p: BridgePuzzle, beams: Collection<Beam>, at: Float): Strain {
        val all = p.road + beams
        val joints = all.flatMap { listOf(it.a, it.b) }.toSet().filter { it !in p.anchors }
        val n = joints.size * 2; val index = HashMap<Joint, Int>(); for ((i, j) in joints.withIndex()) index[j] = 2 * i
        val m = Array(n) { DoubleArray(n + 1) }
        for (i in 0 until n) m[i][i] = 1e-4
        fun stiff(b: Beam) = 400.0 / b.long
        for (b in all) { val cx = (b.b.x - b.a.x) / b.long.toDouble(); val cy = (b.b.y - b.a.y) / b.long.toDouble(); val k = stiff(b); val c = doubleArrayOf(-cx, -cy, cx, cy); val ids = intArrayOf(index[b.a] ?: -9, (index[b.a] ?: -9) + 1, index[b.b] ?: -9, (index[b.b] ?: -9) + 1)
            for (i in 0..3) if (ids[i] >= 0) for (j in 0..3) if (ids[j] >= 0) m[ids[i]][ids[j]] += k * c[i] * c[j] }
        // the weight of the beams themselves, and the cart between two joints of the road
        for (b in all) for (j in listOf(b.a, b.b)) index[j]?.let { m[it + 1][n] -= 0.12 * b.long }
        val x = at.coerceIn(0f, p.cfg.gap.toFloat()); val x0 = minOf(x.toInt(), p.cfg.gap - 1); val f = x - x0
        index[Joint(x0, 0)]?.let { m[it + 1][n] -= p.cfg.load * (1.0 - f) }; index[Joint(x0 + 1, 0)]?.let { m[it + 1][n] -= p.cfg.load * f.toDouble() }
        for (c in 0 until n) { var r = c; for (i in c + 1 until n) if (abs(m[i][c]) > abs(m[r][c])) r = i; val t = m[c]; m[c] = m[r]; m[r] = t
            for (i in c + 1 until n) { val q = m[i][c] / m[c][c]; if (q != 0.0) for (j in c..n) m[i][j] -= q * m[c][j] } }
        val u = DoubleArray(n); for (i in n - 1 downTo 0) { var s = m[i][n]; for (j in i + 1 until n) s -= m[i][j] * u[j]; u[i] = s / m[i][i] }
        val stress = HashMap<Beam, Float>(); var worst: Beam? = null; var top = 0f
        for (b in all) { val cx = (b.b.x - b.a.x) / b.long.toDouble(); val cy = (b.b.y - b.a.y) / b.long.toDouble(); fun d(j: Joint, o: Int) = index[j]?.let { u[it + o] } ?: 0.0
            val v = (stiff(b) * ((d(b.b, 0) - d(b.a, 0)) * cx + (d(b.b, 1) - d(b.a, 1)) * cy) / (HOLD * (if (b.a.y == 0 && b.b.y == 0 && b in p.road) 1.6 else 1.0))).toFloat(); stress[b] = v; if (abs(v) > top) { top = abs(v); worst = b } }
        val far = u.maxOfOrNull { abs(it) } ?: 0.0
        val falls = far > 0.45 || top > 1f
        return Strain(at, stress, joints.associateWith { floatArrayOf(u[index[it]!!].toFloat(), u[index[it]!! + 1].toFloat()) }, if (falls && far <= 0.45) worst else null, falls)
    }

    fun make(cfg: BridgeCfg): BridgePuzzle {
        for (attempt in 0 until 200) return attempt(cfg, Rng(cfg.seed + attempt * 7919)) ?: continue
        error("no bridge for seed ${cfg.seed}")
    }

    /** All the beams there is room for, and then one after the other away as long as the cart still gets over. */
    fun attempt(cfg: BridgeCfg, rng: Rng): BridgePuzzle? {
        val anchors = HashSet<Joint>()
        for (x in intArrayOf(0, cfg.gap)) for (y in -cfg.down..0) anchors.add(Joint(x, y))
        if (cfg.rock) { val x = 1 + rng.int(cfg.gap - 1); if (cfg.gap >= 5 && (x == 1 || x == cfg.gap - 1)) return null; anchors.add(Joint(x, -cfg.down - (if (cfg.down == 0) 1 else 0))) }
        val blank = BridgePuzzle(cfg, anchors, emptyList())
        val g = BridgeGame(BridgePuzzle(cfg, anchors, List(200) { Beam(Joint(0, 0), Joint(0, 0)) }))
        val all = ArrayList<Beam>()
        val joints = (0..cfg.gap).flatMap { x -> (-cfg.down..cfg.up).map { Joint(x, it) } } + anchors
        for (a in joints.toSet()) for (b in joints.toSet()) { val m = if (near(a, b)) beam(a, b) else continue; if (m !in all && g.can(m)) all.add(m) }
        if (ride(blank, all).last().falls) return null
        // a few such ways, and the one with the fewest beams
        var best: List<Beam> = all
        repeat(8) { var now: List<Beam> = all
            for (b in rng.shuffle(all.toMutableList())) { val less = now - b; if (!ride(blank, less).last().falls) now = less }
            if (now.size < best.size) best = now }
        // from the banks to the middle
        return BridgePuzzle(cfg, anchors, best.sortedBy { minOf(it.a.x + it.b.x, 2 * cfg.gap - it.a.x - it.b.x) })
    }
}
