package com.pugroups.charara.logic

import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sqrt

/** A board screwed at its two end points. Boards of one `layer` have one colour and lie at one height, so they stop each other. */
class Plank(val a: Int, val b: Int, val layer: Int)

/** `pick` is the number of the layout that PlankGen.search chose for this level (-1: not chosen yet). */
class PlankCfg(val planks: Int, val spare: Int, val seed: Int, val pick: Int = -1) {
    val w = 4
    val h = 5

    companion object {
        /** How many more holes can be bought. */
        const val MORE = 2
        private const val FIRST = 22
        val COUNT = FIRST + MoreBoards.PLANKS.size / 3
        /** Found with PlankGen.search, which is too slow to run on a phone; search again when the rules change (PlanksTest fails then). */
        private val PICKS = intArrayOf(10, 5, 13, 1, 13, 8, 13, 3, 10, 12, 2, 1, 6, 0, 0, 6, 29, 0, 11, 32, 13, 10)
        fun of(ref: Int): PlankCfg {
            val r = ref.coerceIn(0, COUNT - 1)
            val m = (r - FIRST) * 3
            return if (r < FIRST) plan(r, 7300 + r * 61, PICKS.getOrElse(r) { -1 }) else plan(MoreBoards.PLANKS[m], MoreBoards.PLANKS[m + 1], MoreBoards.PLANKS[m + 2])
        }
        fun plan(k: Int, seed: Int, pick: Int): PlankCfg {
            return PlankCfg(4 + k * 6 / (FIRST - 1), if (k < 15) 2 else 1, seed, pick)
        }
    }
}

class PlankPuzzle(val cfg: PlankCfg, val planks: List<Plank>) {
    /** One way to clear it. It takes a moment to find, so it is looked for when it is asked for. */
    val solution: List<Pair<Int, Int>> by lazy { PlankGame(this).solve() ?: error("plank level ${cfg.seed} cannot be cleared") }

    /** The grid points that have a screw at the start (point = y * w + x). */
    val joints: List<Int> = planks.flatMap { listOf(it.a, it.b) }.distinct().sorted()

    /** How long plank p is between its two screws, in grid steps. */
    fun length(p: Int): Double {
        val pl = planks[p]
        val x = (pl.a % cfg.w - pl.b % cfg.w).toDouble(); val y = (pl.a / cfg.w - pl.b / cfg.w).toDouble()
        return sqrt(x * x + y * y)
    }

    /** The direction from its screw `from` to its other one, as it was built: whole degrees, 0 to the right, 90 down. */
    fun builtAngle(p: Int, from: Int): Int {
        val pl = planks[p]
        val to = if (pl.a == from) pl.b else pl.a
        return Math.toDegrees(atan2((to / cfg.w - from / cfg.w).toDouble(), (to % cfg.w - from % cfg.w).toDouble())).roundToInt()
    }
}

/**
 * Tapping a screw lifts it, and it goes into a free hole. A board left on one screw swings down until it hangs straight, or
 * until it comes to rest against something: a screw (also one that was put away in a hole of the board) or a board of its own
 * colour. When what holds it up goes, it swings on. A board with no screw left falls, but it may be caught: lying on screws or
 * boards of its colour on both sides of its middle it stays there, and covers what is behind it, until they go. A hole takes a
 * screw only when it is empty and no board lies over it. A screw put away can be moved again to another free hole.
 */
class PlankGame(val puzzle: PlankPuzzle) {
    private val w = puzzle.cfg.w

    /** Screws taken out, in order: the grid point each came from -> the hole it went to (-1, -2, ... are the spare holes). */
    val moved = LinkedHashMap<Int, Int>()

    /** The direction of each board from the screw it hangs on, in degrees; it only counts for a board on one screw. */
    val angle = IntArray(puzzle.planks.size) { 0 }
    private val loose = BooleanArray(puzzle.planks.size)

    /** How many spare holes there are; more can be bought. */
    var spare = puzzle.cfg.spare

    fun screwed(j: Int) = j !in moved
    /** Is board p still there: screwed, hanging or caught by others? */
    fun present(p: Int) = !gone[p]
    private val gone = BooleanArray(puzzle.planks.size)

    /** Has board p no screw any more? Then its middle is at [midX], [midY] and it points to `angle`. */
    fun free(p: Int) = free[p]
    private val free = BooleanArray(puzzle.planks.size)
    val midX = DoubleArray(puzzle.planks.size)
    val midY = DoubleArray(puzzle.planks.size)
    /** Does board p lie on others without a screw of its own? */
    fun caught(p: Int) = free[p] && !gone[p]
    /** When set, the way of every board that falls in the next move is written here: x, y of its middle and its angle, over and over. */
    var ways: HashMap<Int, ArrayList<Double>>? = null
    val left get() = puzzle.planks.indices.count { present(it) }
    val won get() = left == 0

    /** The one point a swinging board hangs from, or -1 when it is screwed at both ends (or has fallen). */
    fun pivot(p: Int): Int {
        val pl = puzzle.planks[p]
        return when {
            screwed(pl.a) == screwed(pl.b) -> -1
            screwed(pl.a) -> pl.a
            else -> pl.b
        }
    }

    /** The two ends of board p when it points to `deg`: x1, y1, x2, y2 in grid steps. */
    private fun ends(p: Int, deg: Int): DoubleArray {
        if (free[p]) return lying(p, midX[p], midY[p], deg)
        val o = pivot(p)
        val pl = puzzle.planks[p]
        if (o < 0) return doubleArrayOf((pl.a % w).toDouble(), (pl.a / w).toDouble(), (pl.b % w).toDouble(), (pl.b / w).toDouble())
        val x = (o % w).toDouble()
        val y = (o / w).toDouble()
        val l = puzzle.length(p)
        val d = (deg % 360 + 360) % 360
        return doubleArrayOf(x, y, x + COS[d] * l, y + SIN[d] * l)
    }

    private fun lying(p: Int, x: Double, y: Double, deg: Int): DoubleArray {
        val l = puzzle.length(p) / 2
        val d = (deg % 360 + 360) % 360
        return doubleArrayOf(x - COS[d] * l, y - SIN[d] * l, x + COS[d] * l, y + SIN[d] * l)
    }

    /** What stopped the last try of [fits]: where it touches, x and y. */
    private val touch = ArrayList<Double>()

    /** May the free board p go from where it is to (x, y, deg)? It may always move away from what it touches. */
    private fun fits(p: Int, x: Double, y: Double, deg: Int): Boolean {
        val old = lying(p, midX[p], midY[p], angle[p])
        val e = lying(p, x, y, deg)
        touch.clear()
        for (j in puzzle.joints) {
            if (!(screwed(j) || moved.containsValue(j))) continue
            val jx = (j % w).toDouble(); val jy = (j / w).toDouble()
            val r = pointDist(jx, jy, e) - HALF - SCREW
            if (r < 0.0 && r <= pointDist(jx, jy, old) - HALF - SCREW + 1e-9) { touch.add(jx); touch.add(jy) }
        }
        for (q in puzzle.planks.indices) {
            if (q == p || puzzle.planks[q].layer != puzzle.planks[p].layer || gone[q]) continue
            val f = ends(q, angle[q])
            val r = boardDist(e, f) - 2 * HALF
            if (r < 0.0 && r <= boardDist(old, f) - 2 * HALF + 1e-9) {
                // the place of the other board that is nearest: one of the four ends, or what lies across from it
                var bx = f[0]; var by = f[1]; var best = 9.0
                fun look(px: Double, py: Double, d: Double) { if (d < best) { best = d; bx = px; by = py } }
                look(f[0], f[1], pointDist(f[0], f[1], e)); look(f[2], f[3], pointDist(f[2], f[3], e))
                for (k in 0..1) { val d = pointDist(e[2 * k], e[2 * k + 1], f); look(e[2 * k], e[2 * k + 1], d) }
                touch.add(bx); touch.add(by)
            }
        }
        return touch.isEmpty()
    }

    /** One small step of a falling board; false when it lies still. */
    private fun fall(p: Int): Boolean {
        fun go(x: Double, y: Double, deg: Int): Boolean {
            midX[p] = x; midY[p] = y; angle[p] = (deg % 360 + 360) % 360
            ways?.getOrPut(p) { ArrayList() }?.let { it.add(x); it.add(y); it.add(deg.toDouble()) }
            if (y > puzzle.cfg.h + 2.6) gone[p] = true
            return true
        }
        val x = midX[p]; val y = midY[p]; val a = angle[p]
        if (fits(p, x, y + STEP, a)) return go(x, y + STEP, a)
        val at = touch.toDoubleArray()
        var left = false; var right = false
        for (i in at.indices step 2) if (at[i] < x) left = true else right = true
        val d = (a % 360 + 360) % 360
        val slope = kotlin.math.abs(SIN[d])
        // held on both sides and lying nearly level: it stays
        if (left && right && slope <= STEEP) return false
        if (!(left && right)) {
            // it tips over what it lies on
            val cx = at[0]; val cy = at[1]
            for (by in if (right) intArrayOf(-1, 1) else intArrayOf(1, -1)) {
                val c = COS[(by + 360) % 360]; val s = SIN[(by + 360) % 360]
                val nx = cx + (x - cx) * c - (y - cy) * s; val ny = cy + (x - cx) * s + (y - cy) * c
                if (ny > y + 1e-9 && fits(p, nx, ny, a + by)) return go(nx, ny, a + by)
            }
        }
        if (slope > STEEP) {
            val k = if (SIN[d] > 0) STEP else -STEP
            if (fits(p, x + COS[d] * k, y + SIN[d] * k, a)) return go(x + COS[d] * k, y + SIN[d] * k, a)
        }
        return false
    }

    /** How near board p, pointing to `deg`, comes to anything that would stop it: below 0 it is inside it. */
    private fun room(p: Int, deg: Int): Double {
        val e = ends(p, deg)
        val o = pivot(p)
        var best = 9.0
        for (j in puzzle.joints) {
            if (j == o || !(screwed(j) || moved.containsValue(j))) continue
            best = minOf(best, pointDist((j % w).toDouble(), (j / w).toDouble(), e) - HALF - SCREW)
        }
        for (q in puzzle.planks.indices) {
            if (q == p || puzzle.planks[q].layer != puzzle.planks[p].layer || !present(q)) continue
            best = minOf(best, boardDist(e, ends(q, angle[q])) - 2 * HALF)
        }
        return best
    }

    private fun canPoint(p: Int, from: Int, to: Int): Boolean {
        val r = room(p, to)
        return r >= 0.0 || r > room(p, from)
    }

    /** Lets every loose board swing down, all together, a degree at a time, until each hangs straight or leans on something. */
    private fun settle() {
        for (p in puzzle.planks.indices) {
            val o = pivot(p)
            if (o >= 0 && !loose[p]) { loose[p] = true; angle[p] = puzzle.builtAngle(p, o) }
        }
        var any = true
        var rounds = 0
        while (any && rounds++ < 3000) {
            any = false
            for (p in puzzle.planks.indices) {
                if (gone[p]) continue
                if (free[p]) { if (fall(p)) any = true; continue }
                if (pivot(p) < 0) continue
                val off = offDown(angle[p])
                if (off == 0) continue
                val next = angle[p] + (if (off > 0) -1 else 1)
                if (canPoint(p, angle[p], next)) { angle[p] = next; any = true }
            }
        }
    }

    /** Does board p lean on something instead of hanging straight down? */
    fun leans(p: Int) = present(p) && !free[p] && pivot(p) >= 0 && offDown(angle[p]) != 0

    /** How many degrees board p could be turned from where it rests, in direction `by` (1 or -1), before it hits something. */
    fun sweep(p: Int, by: Int): Int {
        var n = 0
        while (n < 170 && canPoint(p, angle[p] + n * by, angle[p] + (n + 1) * by)) n++
        return n
    }

    /** Does board p, where it is now, lie over grid point j (so that no screw fits in)? */
    fun over(p: Int, j: Int): Boolean =
        present(p) && pointDist((j % w).toDouble(), (j / w).toDouble(), ends(p, angle[p])) < HALF + SCREW - 1e-6

    fun covered(j: Int) = puzzle.planks.indices.any { over(it, j) }

    /** The holes a lifted screw may go to now. */
    fun freeHoles(): List<Int> {
        val taken = moved.values.toHashSet()
        return (1..spare).map { -it }.filter { it !in taken } +
            puzzle.joints.filter { !screwed(it) && it !in taken && !covered(it) }
    }
    val places get() = freeHoles().size

    /** Does the screw at this joint still hold a board? */
    fun holds(j: Int) = screwed(j) && puzzle.planks.any { it.a == j || it.b == j }

    /** Is there a screw put away in this hole? */
    fun parked(hole: Int) = moved.containsValue(hole)

    /** Moves the screw of joint j, or the one put away in hole j, to a free hole; the boards swing to where they rest. */
    fun tap(j: Int, hole: Int): Boolean {
        if (hole !in freeHoles()) return false
        // where the boards are that this screw is the last to hold
        val drop = if (j >= 0 && holds(j)) puzzle.planks.indices.filter { !free[it] && pivot(it) == j }.map { it to ends(it, angle[it]) } else emptyList()
        ways?.clear()
        if (j >= 0 && holds(j)) moved[j] = hole
        else {
            if (!parked(j)) return false
            moved[moved.entries.first { it.value == j }.key] = hole
        }
        for ((p, e) in drop) {
            // from now on it points from its first end to its second one
            if (puzzle.planks[p].a != j) angle[p] = (angle[p] + 180) % 360
            free[p] = true; midX[p] = (e[0] + e[2]) / 2; midY[p] = (e[1] + e[3]) / 2
        }
        settle()
        made.add(j); made.add(hole)
        return true
    }

    val lost get() = !won && places <= 0

    /** Every move so far: screw, hole, screw, hole... */
    private val made = ArrayList<Int>()

    /** The state to go on from later; null when it needs holes that were bought (or all is done). */
    fun keep(): Kept? = if (won || moved.values.any { it < -puzzle.cfg.spare } || copy().also { it.spare = puzzle.cfg.spare }.lost) null
        else mapOf("d" to made.size, "l" to made.toList())

    fun resume(j: J) {
        val list = Keep.ints(j["l"])
        // it may have been played with more holes than there are now
        spare = puzzle.cfg.spare + PlankCfg.MORE
        for (i in 0 until list.size / 2) require(tap(list[2 * i], list[2 * i + 1]))
        spare = puzzle.cfg.spare
        require(!won && !lost)
    }

    fun good(k: Kept): Boolean = PlankGame(puzzle).also { it.resume(J(k)) }.solve(700) != null

    fun copy(): PlankGame {
        val g = PlankGame(puzzle)
        g.moved.putAll(moved)
        angle.copyInto(g.angle)
        loose.copyInto(g.loose)
        free.copyInto(g.free); gone.copyInto(g.gone); midX.copyInto(g.midX); midY.copyInto(g.midY)
        g.spare = spare
        return g
    }

    /** The fewest more holes, up to `most`, with which every board can still be brought down; 0 when that was not found. */
    fun rescue(most: Int): Int = (1..most).firstOrNull { n -> copy().also { it.spare += n }.solve(700) != null } ?: 0

    private fun key() = moved.keys.sorted().joinToString(",") + "|" + moved.values.map { if (it < 0) -1 else it }.sorted().joinToString(",") + "|" +
        puzzle.planks.indices.joinToString(",") { if (!present(it)) "x" else if (free(it)) "${angle[it]}:${(midX[it] * 20).roundToInt()}:${(midY[it] * 20).roundToInt()}" else if (pivot(it) >= 0) angle[it].toString() else "" }

    /** Every move worth trying: the spare holes are all alike, so one of them is enough. */
    private fun options(): List<Pair<Int, Int>> {
        val holes = freeHoles()
        val choices = holes.filter { it >= 0 } + listOfNotNull(holes.firstOrNull { it < 0 })
        return (puzzle.joints.filter { holds(it) } + moved.values).flatMap { j -> choices.filter { j >= 0 || it >= 0 }.map { j to it } }
    }

    private class Step(val game: PlankGame, val before: Step?, val move: Pair<Int, Int>?, val depth: Int, val cost: Int)

    /** Moves (screw, hole) that bring every board down from here; null when no way was found. A short way when one is found soon, else any. */
    fun solve(limit: Int = 1500): List<Pair<Int, Int>>? {
        if (won) return emptyList()
        fun cost(g: PlankGame, depth: Int) = depth + puzzle.planks.indices.sumOf { if (!g.present(it)) 0 else if (g.free(it)) 2 else if (g.pivot(it) >= 0) 3 else 5 as Int }
        val known = HashSet<String>()
        val queue = java.util.PriorityQueue<Step>(compareBy({ it.cost }, { -it.depth }))
        queue.add(Step(copy(), null, null, 0, 0)); known.add(key())
        var looked = 0
        while (queue.isNotEmpty() && looked++ < SOON) {
            val s = queue.poll()
            for (m in s.game.options()) {
                val c = s.game.copy()
                if (!c.tap(m.first, m.second) || !known.add(c.key())) continue
                val n = Step(c, s, m, s.depth + 1, cost(c, s.depth + 1))
                if (c.won) { val out = ArrayList<Pair<Int, Int>>(); var p: Step? = n; while (p?.move != null) { out.add(p.move!!); p = p.before }; return out.reversed() }
                if (!c.lost) queue.add(n)
            }
        }
        if (queue.isEmpty()) return null
        val seen = HashSet<String>()
        val path = ArrayList<Pair<Int, Int>>()
        fun go(g: PlankGame): Boolean {
            if (g.won) return true
            if (seen.size > limit || !seen.add(g.key())) return false
            for ((j, h) in g.options()) {
                val c = g.copy()
                if (!c.tap(j, h)) continue
                path.add(j to h)
                if (go(c)) return true
                path.removeAt(path.lastIndex)
            }
            return false
        }
        return if (go(copy())) path else null
    }

    companion object {
        /** Half the width of a board, and how far a screw keeps a board's edge from its middle, in grid steps. */
        const val HALF = 0.2
        const val SCREW = 0.15
        private const val STEP = 0.04
        /** How many places [solve] looks at for a short way. */
        private const val SOON = 90
        /** From this slope on (its sine) a board slides off what it lies on: about 24 degrees. */
        private const val STEEP = 0.41
        private val COS = DoubleArray(360) { StrictMath.cos(Math.toRadians(it.toDouble())) }
        private val SIN = DoubleArray(360) { StrictMath.sin(Math.toRadians(it.toDouble())) }

        /** Degrees from hanging straight down, -179..180. */
        fun offDown(deg: Int): Int { val d = ((deg - 90) % 360 + 360) % 360; return if (d > 180) d - 360 else d }

        fun pointDist(x: Double, y: Double, e: DoubleArray): Double {
            val dx = e[2] - e[0]
            val dy = e[3] - e[1]
            val l = dx * dx + dy * dy
            val t = if (l == 0.0) 0.0 else (((x - e[0]) * dx + (y - e[1]) * dy) / l).coerceIn(0.0, 1.0)
            val px = e[0] + dx * t - x
            val py = e[1] + dy * t - y
            return sqrt(px * px + py * py)
        }

        fun boardDist(p: DoubleArray, q: DoubleArray): Double {
            fun side(ax: Double, ay: Double, bx: Double, by: Double, cx: Double, cy: Double) = (bx - ax) * (cy - ay) - (by - ay) * (cx - ax)
            val a = side(p[0], p[1], p[2], p[3], q[0], q[1])
            val b = side(p[0], p[1], p[2], p[3], q[2], q[3])
            val c = side(q[0], q[1], q[2], q[3], p[0], p[1])
            val d = side(q[0], q[1], q[2], q[3], p[2], p[3])
            if (a * b < 0 && c * d < 0) return 0.0
            return minOf(minOf(pointDist(p[0], p[1], q), pointDist(p[2], p[3], q)), minOf(pointDist(q[0], q[1], p), pointDist(q[2], q[3], p)))
        }
    }
}

object PlankGen {
    /** Boards of this many heights at most: few, so that many of them can stop each other. */
    private const val LAYERS = 4

    /** The level of this config; it can always be cleared. */
    fun make(cfg: PlankCfg): PlankPuzzle {
        return build(cfg, Rng(cfg.seed + (if (cfg.pick >= 0) cfg.pick else search(cfg)) * 7919)) ?: error("no plank level for seed ${cfg.seed}")
    }

    /** The number of a layout that can be cleared; of a few, the one in which careless play goes wrong most often (the first ones are easy). */
    fun search(cfg: PlankCfg): Int {
        var best = -1
        var bestScore = -1
        var found = 0
        val easy = cfg.planks <= 4
        for (attempt in 0 until 3000) {
            val rng = Rng(cfg.seed + attempt * 7919)
            val p = build(cfg, rng) ?: continue
            if (PlankGame(p).solve(300) == null) continue
            var score = 0
            repeat(8) {
                val g = PlankGame(p)
                var leaned = false; var caught = false
                var n = 0
                while (!g.won && !g.lost && n++ < 60) {
                    val js = p.joints.filter { j -> g.holds(j) }.ifEmpty { g.moved.values.filter { it >= 0 }.ifEmpty { g.moved.values.toList() } }
                    val hs = g.freeHoles()
                    g.tap(js[rng.int(js.size)], hs[rng.int(hs.size)])
                    if (p.planks.indices.any { i -> g.leans(i) }) leaned = true
                    if (p.planks.indices.any { i -> g.caught(i) }) caught = true
                }
                if (leaned) score += 1
                if (caught) score += 2
                if (g.lost) score += if (easy) 0 else 3
            }
            if (score > bestScore) { bestScore = score; best = attempt }
            if (++found >= 14) break
        }
        return best
    }

    private fun build(cfg: PlankCfg, rng: Rng): PlankPuzzle? {
        val w = cfg.w
        fun line(a: Int, b: Int) = doubleArrayOf((a % w).toDouble(), (a / w).toDouble(), (b % w).toDouble(), (b / w).toDouble())
        val planks = ArrayList<Plank>()
        val joints = HashSet<Int>()
        var tries = 0
        while (planks.size < cfg.planks && tries++ < 400) {
            // most boards share a screw with one that is there already
            val a = if (joints.isEmpty() || rng.next() < 0.25) rng.int(w * cfg.h) else joints.sorted()[rng.int(joints.size)]
            val b = rng.int(w * cfg.h)
            val e = line(a, b)
            if (a == b || hypot(e[2] - e[0], e[3] - e[1]) > 3.7 || planks.any { (it.a == a && it.b == b) || (it.a == b && it.b == a) }) continue
            // a board lies over no screw but its own two
            if (joints.any { it != a && it != b && PlankGame.pointDist((it % w).toDouble(), (it / w).toDouble(), e) < 0.42 }) continue
            if (planks.any { p -> listOf(a, b).any { it != p.a && it != p.b && PlankGame.pointDist((it % w).toDouble(), (it / w).toDouble(), line(p.a, p.b)) < 0.42 } }) continue
            val layer = (0 until LAYERS).firstOrNull { l -> planks.none { it.layer == l && PlankGame.boardDist(line(it.a, it.b), e) < 0.5 } } ?: continue
            planks.add(Plank(a, b, layer)); joints.add(a); joints.add(b)
        }
        return if (planks.size == cfg.planks) PlankPuzzle(cfg, planks) else null
    }
}
