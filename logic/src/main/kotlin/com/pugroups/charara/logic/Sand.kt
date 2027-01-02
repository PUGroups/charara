package com.pugroups.charara.logic

/** The size of a sand level: how many colours, how many rocks, whether a pocket of grey sand lies between them, how much is needed (in hundredths), and the seed. */
class SandCfg(val colors: Int, val rocks: Int, val grey: Int, val cross: Boolean, val need: Int, val seed: Int) {
    companion object {
        val COUNT = GameBoards.SAND.size
        fun of(ref: Int): SandCfg { val r = ref.coerceIn(0, COUNT - 1); return plan(GameBoards.hard(r), GameBoards.SAND[r]) }

        /** `k` is how hard, 0 to 47. */
        fun plan(k: Int, seed: Int): SandCfg = SandCfg(if (k < 2) 1 else if (k < 14) 2 else if (k < 38) 3 else 4, 1 + k / 12, if (k in 20..37) 1 else 0, k >= 6, 50 + k * 25 / 47, seed)
    }
}

/** `cell` is the box of earth from the top row down. Bottle b stands under the columns `mouth[b]` until `mouth[b] + MOUTH` and wants `need[b]` grains of colour b. `way[b]` is a way from its sand to it. */
class SandPuzzle(val cfg: SandCfg, val cell: ByteArray, val mouth: IntArray, val need: IntArray, val poured: IntArray, val way: List<List<Int>>)

/** Loose sand in firm earth: where the finger digs, the sand runs down by itself. Every bottle wants its own colour, and hardly anything else. */
class SandGame(val puzzle: SandPuzzle) {
    val cell = puzzle.cell.copyOf()
    private val rng = Rng(7)
    /** What has come into each bottle, grain by grain as runs of a colour. */
    class Run(val color: Int, var n: Int)
    val inside = List(puzzle.mouth.size) { ArrayList<Run>() }
    val right = IntArray(inside.size)
    val wrong = IntArray(inside.size)
    /** Something moved at the last step. */
    var moving = false
        private set
    var dug = 0
        private set
    /** Counts up whenever the picture changed. */
    var stamp = 1
        private set
    val won get() = inside.indices.all { right[it] >= puzzle.need[it] }
    val spoilt get() = wrong.indices.firstOrNull { wrong[it] > SPOIL } ?: -1
    /** No longer enough sand of a colour is left. */
    fun short(): Int { val n = IntArray(inside.size); for (c in cell) if (c >= SAND && c - SAND < n.size) n[c - SAND]++; return n.indices.firstOrNull { right[it] + n[it] < puzzle.need[it] } ?: -1 }

    /** Takes away the earth within `r` of (x, y). True when there was any. */
    fun dig(x: Float, y: Float, r: Float): Boolean {
        var any = false
        for (b in maxOf(0, (y - r).toInt())..minOf(H - 1, (y + r).toInt())) for (a in maxOf(0, (x - r).toInt())..minOf(W - 1, (x + r).toInt()))
            if (cell[b * W + a] == EARTH && (a + 0.5f - x) * (a + 0.5f - x) + (b + 0.5f - y) * (b + 0.5f - y) <= r * r) { cell[b * W + a] = EMPTY; any = true; dug++ }
        if (any) { stamp++; moving = true }
        return any
    }

    /** Every loose grain falls by one cell, or slides down to one side. */
    fun step() {
        moving = false
        val flip = rng.int(2) == 0
        for (y in H - 1 downTo 0) for (i in 0 until W) {
            val x = if (flip) i else W - 1 - i
            val at = y * W + x
            val c = cell[at]
            if (c < SAND) continue
            if (y == H - 1) {
                val b = puzzle.mouth.indices.firstOrNull { x >= puzzle.mouth[it] && x < puzzle.mouth[it] + MOUTH } ?: continue
                cell[at] = EMPTY; moving = true
                val k = c - SAND
                if (k == b) right[b]++ else wrong[b]++
                val l = inside[b]; if (l.isNotEmpty() && l.last().color == k) l.last().n++ else l.add(Run(k, 1))
                continue
            }
            val d = at + W
            if (cell[d] == EMPTY) { cell[d] = c; cell[at] = EMPTY; moving = true; continue }
            val s = if (rng.int(2) == 0) 1 else -1
            for (q in intArrayOf(s, -s)) { if (x + q < 0 || x + q >= W) continue; if (cell[d + q] == EMPTY && cell[at + q] == EMPTY) { cell[d + q] = c; cell[at] = EMPTY; moving = true; break } }
        }
        if (moving) stamp++
    }

    companion object {
        const val W = 84; const val H = 112; const val MOUTH = 10
        const val EMPTY: Byte = 0; const val EARTH: Byte = 1; const val ROCK: Byte = 2; const val SAND: Byte = 3
        /** The grey sand that nobody wants. */
        const val GREY = 9
        /** So many wrong grains a bottle forgives. */
        const val SPOIL = 14
        const val DIG = 3.4f
    }
}

object Sands {
    private const val W = SandGame.W
    private const val H = SandGame.H
    private const val B = 4
    private const val CW = W / B
    private const val CH = H / B

    fun make(cfg: SandCfg): SandPuzzle {
        for (attempt in 0 until 3000) return attempt(cfg, Rng(cfg.seed + attempt * 7919)) ?: continue
        error("no sand level for seed ${cfg.seed}")
    }

    /** Pockets of sand and rocks are laid into the earth; then ways are looked for that lead down steeply enough and do not meet. */
    fun attempt(cfg: SandCfg, rng: Rng): SandPuzzle? {
        val n = cfg.colors
        val cell = ByteArray(W * H) { SandGame.EARTH }
        val mouth = IntArray(n) { ((it + 0.5f) * W / n).toInt() - SandGame.MOUTH / 2 }
        val order = rng.shuffle((0 until n).toMutableList())
        class Blob(val x: Float, val y: Float, val rx: Float, val ry: Float)
        val blobs = ArrayList<Blob>()
        fun lay(y0: Int, y1: Int, rx: Float, ry: Float, x: Float? = null): Blob? {
            for (i in 0 until 60) { val b = Blob(x ?: (rx + 2f + rng.next().toFloat() * (W - 2 * rx - 4f)), y0 + rng.next().toFloat() * (y1 - y0), rx, ry)
                if (blobs.all { kotlin.math.abs(it.x - b.x) > it.rx + b.rx + 3f || kotlin.math.abs(it.y - b.y) > it.ry + b.ry + 3f }) { blobs.add(b); return b } }
            return null
        }
        fun fill(b: Blob, c: Int, corner: Boolean) { for (y in 0 until H) for (x in 0 until W) { val u = (x + 0.5f - b.x) / b.rx; val v = (y + 0.5f - b.y) / b.ry; if (if (corner) u * u * u * u + v * v * v * v <= 1f else u * u + v * v <= 1f) cell[y * W + x] = c.toByte() } }
        val big = if (n < 3) 9f else if (n == 3) 8f else 7f
        val own = arrayOfNulls<Blob>(n)
        for (k in order) { val b = lay(10, if (cfg.cross) 48 else 20, big, big * 0.8f, if (cfg.cross) null else mouth[k] + SandGame.MOUTH / 2f + (rng.next().toFloat() - 0.5f) * 8f) ?: return null; own[k] = b }
        // in some levels the sand must go over to another side
        if (cfg.cross && own.indices.none { kotlin.math.abs(own[it]!!.x - mouth[it] - SandGame.MOUTH / 2f) > 14f }) return null
        val grey = (0 until cfg.grey).map { lay(30, 76, 5.5f, 4.5f) ?: return null }
        val rocks = (0 until cfg.rocks).map { lay(34, 88, 4f + rng.next().toFloat() * 6f, 2.5f + rng.next().toFloat() * 2.5f) ?: return null }
        for ((k, b) in own.withIndex()) fill(b!!, SandGame.SAND + k, false)
        for (b in grey) fill(b, SandGame.SAND + SandGame.GREY, false)
        for (b in rocks) fill(b, SandGame.ROCK.toInt(), true)
        // the floor: rock between the bottles, falling off towards their mouths
        for (x in 0 until W) { val far = mouth.minOf { if (x < it) it - x else if (x >= it + SandGame.MOUTH) x - it - SandGame.MOUTH + 1 else 0 }; for (y in H - minOf(far, 9) until H) cell[y * W + x] = SandGame.ROCK }

        // ---- the ways, on a coarse grid ----
        val shut = IntArray(CW * CH) { -1 }   // whose it is: 0.. a colour, 90 rock or grey
        for (c in cell.indices) { val v = cell[c]; if (v == SandGame.EARTH) continue; val i = (c / W / B) * CW + c % W / B; shut[i] = if (v == SandGame.ROCK || v - SandGame.SAND == SandGame.GREY) 90 else v - SandGame.SAND }
        val floor = CH - 3
        fun free(x: Int, y: Int, k: Int): Boolean { for (dy in -1..1) for (dx in -1..1) { val a = x + dx; val b = y + dy; if (a < 0 || a >= CW || b < 0 || b >= CH) continue; val s = shut[b * CW + a]; if (s >= 0 && s != k && !(s == 90 && y >= floor - 1)) return false }; return true }
        val ways = arrayOfNulls<List<Int>>(n)
        for (k in rng.shuffle((0 until n).toMutableList())) {
            val b = own[k]!!; val sx = (b.x / B).toInt(); val sy = ((b.y + b.ry * 0.5f) / B).toInt(); val ex = (mouth[k] + SandGame.MOUTH / 2) / B
            val before = IntArray(CW * CH) { -2 }; val q = ArrayDeque<Int>()
            before[sy * CW + sx] = -1; q.add(sy * CW + sx)
            var end = -1
            while (q.isNotEmpty()) { val c = q.removeFirst(); val x = c % CW; val y = c / CW; if (y == CH - 1) { if (x == ex) { end = c; break }; continue }
                for (d in intArrayOf(0, -1, 1).sortedBy { kotlin.math.abs(x + it - ex) }) { val a = x + d; if (a < 0 || a >= CW) continue; val t = (y + 1) * CW + a; if (before[t] != -2 || (y + 1 >= floor && kotlin.math.abs(a - ex) > CH - 1 - y - 1) || (y + 1 < floor && !free(a, y + 1, k))) continue; before[t] = c; q.add(t) } }
            if (end < 0) return null
            val w = ArrayList<Int>(); var c = end; while (c >= 0) { w.add(c); c = before[c] }
            w.reverse()
            for (p in w) if (shut[p] < 0) shut[p] = k
            ways[k] = w.map { (it / CW * B + B / 2) * W + it % CW * B + B / 2 }
        }
        val need = IntArray(n) { k -> cell.count { it == (SandGame.SAND + k).toByte() } * cfg.need / 100 }
        return SandPuzzle(cfg, cell, mouth, need, IntArray(n) { k -> cell.count { it == (SandGame.SAND + k).toByte() } }, ways.map { it!! })
    }

    /** Digs along the points of a way. */
    fun follow(g: SandGame, way: List<Int>) { for (i in 1 until way.size) { val ax = way[i - 1] % W; val ay = way[i - 1] / W; val bx = way[i] % W; val by = way[i] / W; for (k in 0..4) g.dig(ax + (bx - ax) * k / 4f + 0.5f, ay + (by - ay) * k / 4f + 0.5f, SandGame.DIG) } }

    /** Plays the ways one after the other and lets the sand run: does every bottle get what it wants, and how much? */
    fun proves(p: SandPuzzle, straight: Boolean = false): Boolean {
        val g = SandGame(p)
        for (k in p.way.indices) {
            follow(g, if (straight) listOf(p.way[k].first(), (H - 2) * W + p.mouth[k] + SandGame.MOUTH / 2).let { (a, b) -> (0..20).map { i -> (a / W + (b / W - a / W) * i / 20) * W + a % W + (b % W - a % W) * i / 20 } } else p.way[k])
            var i = 0; while (i++ < 900) { g.step(); if (!g.moving) break }
        }
        return g.won && g.spoilt < 0
    }
}
