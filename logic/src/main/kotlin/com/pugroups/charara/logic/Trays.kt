package com.pugroups.charara.logic

import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Things that lie over one another, of several kinds: `over[i]` lists those that lie on thing i. One that nothing lies on can be
 * taken; it goes into a tray, beside those of its kind, and three of a kind vanish. A full tray ends the game.
 */
class TrayPuzzle(val kinds: IntArray, val over: List<IntArray>, val room: Int, val solution: List<Int>)

class TrayGame(val puzzle: TrayPuzzle) {
    val n = puzzle.kinds.size
    /** The kinds as they are now (shuffling changes them). */
    val kinds = puzzle.kinds.copyOf()
    val taken = BooleanArray(n)
    /** The things in the tray, from its first place. */
    val tray = ArrayList<Int>()
    /** How many places the tray has; more can be bought. */
    var room = puzzle.room
    val left get() = taken.count { !it }
    val won get() = left == 0
    val lost get() = !won && tray.size >= room

    /** The fewest more places, up to `most`, with which everything can still be taken; 0 when that was not found. */
    fun rescue(most: Int): Int = (1..most).firstOrNull { n -> copy().also { it.room += n }.solve(1500) != null } ?: 0

    fun free(i: Int) = !taken[i] && puzzle.over[i].all { taken[it] }

    /** The place in the tray that thing i would go to. */
    fun placeFor(i: Int): Int {
        val last = tray.indexOfLast { kinds[it] == kinds[i] }
        return if (last < 0) tray.size else last + 1
    }

    /** Takes thing i; returns the three that vanish (none: an empty list), or null when it cannot be taken. */
    fun take(i: Int): List<Int>? {
        if (lost || !free(i)) return null
        taken[i] = true
        tray.add(placeFor(i), i)
        val same = tray.filter { kinds[it] == kinds[i] }
        if (same.size < 3) return emptyList()
        tray.removeAll(same)
        return same
    }

    /** Puts a thing from the tray back where it lay. */
    fun putBack(i: Int): Boolean {
        if (!tray.remove(i)) return false
        taken[i] = false
        return true
    }

    /** Deals the things that still lie there anew, so that there is a way to take them all. False when no such deal was found. */
    fun shuffle(rng: Rng): Boolean {
        val lying = (0 until n).filter { !taken[it] }
        val was = lying.map { kinds[it] }
        repeat(60) {
            val deal = rng.shuffle(was.toMutableList())
            for ((k, i) in lying.withIndex()) kinds[i] = deal[k]
            if (deal != was && solve(600) != null) return true
        }
        for ((k, i) in lying.withIndex()) kinds[i] = was[k]
        return false
    }

    /** The state to go on from later; null when it only fits into places that were bought (or all is done). */
    fun keep(): Kept? = if (won || tray.size >= puzzle.room) null
        else mapOf("d" to n - left, "t" to Keep.bits(taken), "s" to tray.toList(), "k" to kinds.toList())

    fun resume(j: J) {
        Keep.bits(j["t"], taken); Keep.ints(j["k"], kinds)
        tray.clear(); tray.addAll(Keep.ints(j["s"]))
        require(tray.size < puzzle.room && tray.all { it in 0 until n && taken[it] } && !won)
    }

    /** Can it still be won from a kept state, without buying anything? */
    fun good(k: Kept): Boolean = TrayGame(puzzle).also { it.resume(J(k)) }.solve(1500) != null

    fun copy(): TrayGame { val g = TrayGame(puzzle); kinds.copyInto(g.kinds); taken.copyInto(g.taken); g.tray.addAll(tray); g.room = room; return g }

    /** The things to take from here on so that all vanish, or null when no way was found within `limit` steps. */
    fun solve(limit: Int = 4000): List<Int>? {
        val seen = HashSet<String>()
        val path = ArrayList<Int>()
        fun go(g: TrayGame): Boolean {
            if (g.won) return true
            if (g.lost || seen.size > limit || !seen.add(String(CharArray(n) { if (g.taken[it]) '1' else '0' }))) return false
            val inTray = IntArray(64)
            for (i in g.tray) inTray[kinds[i]]++
            val open = (0 until n).filter { g.free(it) }
            val reach = IntArray(64)
            for (i in open) reach[kinds[i]]++
            // first what completes three, then what can be completed at once, then what uncovers most
            val order = open.sortedByDescending { i ->
                val k = kinds[i]
                (if (inTray[k] + reach[k] >= 3) 1000 else 0) + inTray[k] * 200 + (0 until n).count { !g.taken[it] && i in puzzle.over[it] }
            }.distinctBy { i -> kinds[i] to (0 until n).filter { !g.taken[it] && i in puzzle.over[it] } }
            for (i in order) {
                val c = g.copy()
                c.take(i)
                path.add(i)
                if (go(c)) return true
                path.removeAt(path.lastIndex)
            }
            return false
        }
        return if (go(copy())) path else null
    }

    companion object {
        /**
         * Gives every thing a kind so that taking them in one order works out: `loose` is how many may lie in the tray
         * beside the kinds being completed (more makes a harder level).
         */
        fun deal(over: List<IntArray>, kindCount: Int, room: Int, loose: Int, rng: Rng): TrayPuzzle {
            val n = over.size
            val taken = BooleanArray(n)
            val order = ArrayList<Int>()
            while (order.size < n) {
                val open = (0 until n).filter { !taken[it] && over[it].all { o -> taken[o] } }
                val i = open[rng.int(open.size)]
                taken[i] = true; order.add(i)
            }
            val kinds = IntArray(n)
            // the kinds in the tray while the order is played, with how many of each there are
            val held = LinkedHashMap<Int, Int>()
            var next = 0
            val bag = rng.shuffle(MutableList(n / 3) { it % kindCount })
            for (i in order) {
                val inTray = held.values.sum()
                val fresh = next < bag.size && bag[next] !in held && inTray < loose + 1 && held.size < room - 2 && inTray + 1 < room
                val k = if (held.isEmpty() || (fresh && rng.next() < 0.62)) bag[next++] else {
                    // one place left: only a third of its kind still fits
                    val fit = held.keys.filter { inTray + 1 < room || held[it] == 2 }
                    fit[rng.int(fit.size)]
                }
                kinds[i] = k
                val c = (held[k] ?: 0) + 1
                if (c == 3) held.remove(k) else held[k] = c
            }
            return TrayPuzzle(kinds, over, room, order)
        }
    }
}

// ---------- rubber bands ----------

/** `count` bands on w x h pegs. */
class BandCfg(val w: Int, val h: Int, val count: Int, val colors: Int, val loose: Int, val seed: Int) {
    companion object {
        private const val FIRST = 22
        val COUNT = FIRST + MoreBoards.BANDS.size / 2
        /** Free places in the tray, and how many more can be bought. */
        const val ROOM = 4
        const val MORE = 2
        /** Bands, colours and loose colours of each level. */
        private val PLAN = arrayOf(6 to 2, 9 to 3, 9 to 3, 12 to 3, 12 to 4, 15 to 4, 12 to 4, 15 to 4, 18 to 4, 18 to 5, 15 to 5,
            18 to 5, 21 to 5, 21 to 5, 18 to 5, 24 to 5, 24 to 6, 21 to 6, 27 to 6, 27 to 6, 24 to 6, 30 to 6)
        fun of(ref: Int): BandCfg { val r = ref.coerceIn(0, COUNT - 1); return if (r < FIRST) plan(r, MoreBoards.BANDS_FIRST[r * 2 + 1]) else plan(MoreBoards.BANDS[(r - FIRST) * 2], MoreBoards.BANDS[(r - FIRST) * 2 + 1]) }
        fun plan(k: Int, seed: Int): BandCfg {
            val (count, colors) = PLAN[k]
            return BandCfg(if (count < 12) 3 else if (count < 27) 4 else 5, if (count < 12) 3 else if (count < 18) 4 else 5, count, colors, 1, seed)
        }
    }
}

/** A band stretched round some pegs (y * w + x), in order round them. Later bands lie on earlier ones. */
class Band(val pegs: List<Int>)

class BandPuzzle(val cfg: BandCfg, val bands: List<Band>, val tray: TrayPuzzle)

object BandGen {
    /** How far a band runs from the middle of its pegs, and how thick it is, in peg steps. */
    const val OUT = 0.26
    const val WIDE = 0.17

    fun make(cfg: BandCfg): BandPuzzle {
        for (attempt in 0 until 2000) {
            val rng = Rng(cfg.seed + attempt * 7919)
            val bands = ArrayList<Band>()
            val used = HashSet<List<Int>>()
            val lines = ArrayList<DoubleArray>()
            val seen = ArrayList<BooleanArray>()
            var tries = 0
            while (bands.size < cfg.count && tries++ < 400) {
                val pegs = pick(cfg, rng) ?: continue
                if (pegs.sorted() in used) continue
                // a band that would hide one beneath it is not laid
                val line = outline(cfg, pegs)
                val kept = lines.indices.map { i -> hide(seen[i], lines[i], line) }
                if (lines.indices.any { i -> kept[i].count { it } * 6 < lines[i].size }) continue
                used.add(pegs.sorted()); bands.add(Band(pegs)); lines.add(line)
                for (i in kept.indices) seen[i] = kept[i]
                seen.add(BooleanArray(line.size / 2) { true })
            }
            if (bands.size < cfg.count) continue
            val over = bands.indices.map { i -> (i + 1 until bands.size).filter { meet(lines[i], lines[it]) }.toIntArray() }
            // something must lie on something, but there must be a choice at the start
            val open = over.count { it.isEmpty() }
            if (open < 3 || open > cfg.count * 2 / 3) continue
            return BandPuzzle(cfg, bands, TrayGame.deal(over, cfg.colors, BandCfg.ROOM, cfg.loose, rng))
        }
        error("no band level for seed ${cfg.seed}")
    }

    /** Two pegs side by side or a little apart, or the corners of a small triangle or square. */
    private fun pick(cfg: BandCfg, rng: Rng): List<Int>? {
        val x = rng.int(cfg.w)
        val y = rng.int(cfg.h)
        val shape = SHAPES[if (rng.next() < 0.6) rng.int(5) else rng.int(SHAPES.size)]
        val out = ArrayList<Int>()
        for (i in shape.indices step 2) {
            val px = x + shape[i]
            val py = y + shape[i + 1]
            if (px !in 0 until cfg.w || py !in 0 until cfg.h) return null
            out.add(py * cfg.w + px)
        }
        return out
    }

    /** Corners as x, y steps from the first, clockwise. */
    private val SHAPES = listOf(
        intArrayOf(0, 0, 1, 0), intArrayOf(0, 0, 0, 1), intArrayOf(0, 0, 1, 1), intArrayOf(1, 0, 0, 1), intArrayOf(0, 0, 2, 0), intArrayOf(0, 0, 0, 2),
        intArrayOf(0, 0, 1, 0, 1, 1), intArrayOf(0, 0, 1, 1, 0, 1), intArrayOf(1, 0, 1, 1, 0, 1), intArrayOf(0, 0, 1, 0, 0, 1),
        intArrayOf(0, 0, 1, 0, 1, 1, 0, 1), intArrayOf(1, 0, 2, 1, 1, 2, 0, 1), intArrayOf(1, 0, 2, 1, 0, 1), intArrayOf(0, 0, 2, 0, 1, 1), intArrayOf(0, 0, 2, 0, 2, 1, 0, 1)
    )

    /** The band's middle line as points close together: round its pegs at distance OUT, straight between them. */
    fun outline(cfg: BandCfg, pegs: List<Int>, dense: Boolean = true): DoubleArray {
        val out = ArrayList<Double>()
        val n = pegs.size
        fun px(i: Int) = (pegs[(i % n + n) % n] % cfg.w).toDouble()
        fun py(i: Int) = (pegs[(i % n + n) % n] / cfg.w).toDouble()
        for (i in 0 until n) {
            // the side that comes in and the side that goes out; the band turns round the peg between their outward directions
            val a = atan2(py(i) - py(i - 1), px(i) - px(i - 1)) - Math.PI / 2
            val b = atan2(py(i + 1) - py(i), px(i + 1) - px(i)) - Math.PI / 2
            var turn = b - a
            while (turn <= 1e-9) turn += 2 * Math.PI
            while (turn > 2 * Math.PI) turn -= 2 * Math.PI
            val steps = maxOf(2, (turn / 0.3).toInt())
            for (s in 0..steps) { val t = a + turn * s / steps; out.add(px(i) + cos(t) * OUT); out.add(py(i) + sin(t) * OUT) }
            val len = hypot(px(i + 1) - px(i), py(i + 1) - py(i))
            val k = if (dense) (len / 0.12).toInt() else 0
            for (s in 1 until k) { val u = s.toDouble() / k; out.add(px(i) + (px(i + 1) - px(i)) * u + cos(b) * OUT); out.add(py(i) + (py(i + 1) - py(i)) * u + sin(b) * OUT) }
        }
        return out.toDoubleArray()
    }

    /** Which points of band a can still be seen when band b is laid on it (at least a third must stay). */
    private fun hide(seen: BooleanArray, a: DoubleArray, b: DoubleArray) = BooleanArray(seen.size) { k ->
        seen[k] && !(b.indices step 2).any { j -> abs(a[2 * k] - b[j]) < 0.1 && hypot(a[2 * k] - b[j], a[2 * k + 1] - b[j + 1]) < 0.1 }
    }

    private fun meet(a: DoubleArray, b: DoubleArray): Boolean {
        for (i in a.indices step 2) for (j in b.indices step 2) if (abs(a[i] - b[j]) < WIDE && hypot(a[i] - b[j], a[i + 1] - b[j + 1]) < WIDE * 0.85) return true
        return false
    }
}

// ---------- tiles in a pile ----------

class TileCfg(val w: Int, val h: Int, val layers: Int, val count: Int, val kinds: Int, val loose: Int, val shape: Int, val seed: Int) {
    companion object {
        private const val FIRST = 22
        val COUNT = FIRST + MoreBoards.TILES.size / 2
        const val ROOM = 5
        const val MORE = 2
        private val COUNTS = intArrayOf(9, 15, 21, 24, 27, 33, 30, 36, 39, 45, 42, 48, 51, 57, 51, 60, 63, 69, 60, 72, 75, 81)
        fun of(ref: Int): TileCfg { val r = ref.coerceIn(0, COUNT - 1); return if (r < FIRST) plan(r, MoreBoards.TILES_FIRST[r * 2 + 1]) else plan(MoreBoards.TILES[(r - FIRST) * 2], MoreBoards.TILES[(r - FIRST) * 2 + 1], true) }
        fun plan(k: Int, seed: Int, more: Boolean = false): TileCfg {
            val n = COUNTS[k]
            return TileCfg(if (k == 0) 4 else if (k < 4) 5 else 6, if (k == 0) 3 else if (k < 4) 5 else if (k < 9) 6 else 7,
                if (n < 24) 2 else if (n < 45) 3 else 4, n, if (k == 0) 3 else 4 + k / 5, 1, (if (more) seed else k) % TileGen.SHAPES, seed)
        }
    }
}

/** A tile two half steps wide; `x`, `y` are its left upper corner in half steps, `layer` its height. */
class PileTile(val x: Int, val y: Int, val layer: Int)

class TilePuzzle(val cfg: TileCfg, val tiles: List<PileTile>, val tray: TrayPuzzle)

object TileGen {
    const val SHAPES = 8

    fun make(cfg: TileCfg): TilePuzzle {
        for (attempt in 0 until 400) {
            val rng = Rng(cfg.seed + attempt * 7919)
            val tiles = ArrayList<PileTile>()
            val W = cfg.w * 2
            val H = cfg.h * 2
            fun near(a: PileTile, x: Int, y: Int) = abs(a.x - x) < 2 && abs(a.y - y) < 2
            for (l in 0 until cfg.layers) {
                val shift = l % 2
                // the places of the left upper quarter with their mirror images, those that suit the shape best first
                val groups = ArrayList<Pair<Double, List<PileTile>>>()
                for (y in shift..(H - 2) / 2) for (x in shift..(W - 2) / 2) {
                    if ((x - shift) % 2 != 0 || (y - shift) % 2 != 0) continue
                    val u = abs(x + 1 - cfg.w).toDouble() / cfg.w
                    val v = abs(y + 1 - cfg.h).toDouble() / cfg.h
                    val group = listOf(x to y, W - 2 - x to y, x to H - 2 - y, W - 2 - x to H - 2 - y).distinct().map { PileTile(it.first, it.second, l) }
                    if (l > 0 && group.any { g -> tiles.count { it.layer == l - 1 && near(it, g.x, g.y) } < 2 }) continue
                    groups.add(fit((cfg.shape + l * 3) % SHAPES, u, v) + rng.next() * 0.25 to group)
                }
                groups.sortBy { it.first }
                val want = (cfg.count * SHARE[cfg.layers - 2][l] + 0.5).toInt()
                var put = 0
                for ((_, g) in groups) { if (put >= want) break; tiles.addAll(g); put += g.size }
            }
            // down to the wanted number: from the top, in pairs that mirror each other as long as that goes
            while (tiles.size > cfg.count) {
                val top = tiles.filter { a -> tiles.none { it.layer > a.layer && near(it, a.x, a.y) } }
                val a = top.filter { it.layer > 0 }.ifEmpty { top }.let { it[rng.int(it.size)] }
                val b = tiles.firstOrNull { it !== a && it.layer == a.layer && it.y == a.y && it.x == W - 2 - a.x }
                if (tiles.size == cfg.count + 1 && b != null && attempt < 300) { if (top.any { it.x == W - 2 - it.x }) tiles.remove(top.first { it.x == W - 2 - it.x }) else tiles.remove(a) }
                else { tiles.remove(a); if (b != null && b in top && tiles.size > cfg.count) tiles.remove(b) }
            }
            if (tiles.size < cfg.count) continue
            val over = tiles.map { a -> tiles.indices.filter { tiles[it].layer > a.layer && near(tiles[it], a.x, a.y) }.toIntArray() }
            return TilePuzzle(cfg, tiles, TrayGame.deal(over, cfg.kinds, TileCfg.ROOM, cfg.loose, rng))
        }
        error("no tile level for seed ${cfg.seed}")
    }

    /** How badly a place suits a shape; u, v: how far it is from the middle, 0 to 1. */
    private fun fit(shape: Int, u: Double, v: Double): Double = when (shape) {
        0 -> maxOf(u, v)                 // a block
        1 -> 1 - maxOf(u, v)             // a frame
        2 -> u + v                       // a diamond
        3 -> abs(u - 0.75)               // two pillars
        4 -> minOf(u, v)                 // a cross
        5 -> 1 - v + 0.4 * u             // beams above and below
        6 -> abs(u - v)                  // crossed diagonals
        else -> u - 0.6 * v              // an hourglass
    }

    /** What part of the tiles lies in each layer, for two, three and four layers. */
    private val SHARE = arrayOf(doubleArrayOf(0.62, 0.45), doubleArrayOf(0.48, 0.34, 0.26), doubleArrayOf(0.4, 0.3, 0.22, 0.16))
}
