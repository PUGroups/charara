package com.pugroups.charara.logic

/** The size of a light level: `beams` coloured beams, `mirrors` that can be turned, `split` of them let half of the light through, `walls`, and the fewest turns it should take. */
class LightCfg(val w: Int, val h: Int, val beams: Int, val mirrors: Int, val split: Int, val walls: Int, val turns: Int, val spare: Int, val seed: Int) {
    companion object {
        val COUNT = GameBoards.LIGHT.size
        fun of(ref: Int): LightCfg { val r = ref.coerceIn(0, COUNT - 1); return plan(GameBoards.hard(r), GameBoards.LIGHT[r]) }

        /** `k` is how hard, 0 to 47. */
        fun plan(k: Int, seed: Int): LightCfg = LightCfg(
            w = if (k < 4) 4 else if (k < 14) 5 else if (k < 32) 6 else 7,
            h = if (k < 4) 5 else if (k < 14) 6 else if (k < 32) 8 else 9,
            beams = if (k < 3) 1 else if (k < 20) 2 else 3,
            mirrors = 4 + k * 9 / 47,
            split = if (k < 7) 0 else if (k < 22) 1 else if (k < 38) 2 else 3,
            walls = k / 7,
            turns = minOf(6, 2 + k / 9),
            spare = if (k < 8) 6 else if (k < 20) 4 else if (k < 36) 3 else 2,
            seed = seed
        )
    }
}

/** What stands on a cell. A mirror and a glass (which lets half of the light through) lie like "/" (way 0) or "\" (way 1). */
enum class Lit { NONE, MIRROR, GLASS, WALL, LAMP, SOURCE }

/** Directions: 0 up, 1 right, 2 down, 3 left. Colours are added: 1 red, 2 yellow, 4 blue. `color` of a lamp is the light it needs, of a source what it gives. */
class LightPuzzle(val cfg: LightCfg, val kind: Array<Lit>, val color: IntArray, val dir: IntArray, val start: IntArray, val least: Int) {
    val turns get() = least + cfg.spare
    val turnable = kind.indices.filter { kind[it] == Lit.MIRROR || kind[it] == Lit.GLASS }
    val lamps = kind.indices.filter { kind[it] == Lit.LAMP }
}

/** A straight piece of a beam from cell `a`, `len` cells in direction `dir`; `far` is how long the light has come before it. `out`: it ends at the edge of the board. */
class Ray(val a: Int, val dir: Int, val len: Int, val color: Int, val far: Int, val out: Boolean)

/** Where the light goes: its pieces (when asked for) and what each lamp gets. */
class LightTrace(val puzzle: LightPuzzle) {
    val rays = ArrayList<Ray>()
    val got = IntArray(puzzle.kind.size)
    private val seen = IntArray(puzzle.kind.size * 4)
    private val w = puzzle.cfg.w
    private val h = puzzle.cfg.h
    /** The cells that any light passes, as colours. */
    val lit = IntArray(puzzle.kind.size)

    fun run(way: IntArray, draw: Boolean): LightTrace {
        rays.clear(); got.fill(0); seen.fill(0); lit.fill(0)
        for (i in puzzle.kind.indices) if (puzzle.kind[i] == Lit.SOURCE) go(i, puzzle.dir[i], puzzle.color[i], 0, way, draw)
        return this
    }

    private fun go(from: Int, dir: Int, color: Int, far: Int, way: IntArray, draw: Boolean) {
        if (seen[from * 4 + dir] and color != 0) return
        seen[from * 4 + dir] = seen[from * 4 + dir] or color
        var x = from % w; var y = from / w; var n = 0
        while (true) {
            x += DX[dir]; y += DY[dir]
            if (x < 0 || y < 0 || x >= w || y >= h) { if (draw) rays.add(Ray(from, dir, n, color, far, true)); return }
            n++
            val c = y * w + x
            val k = puzzle.kind[c]
            if (k == Lit.NONE) { lit[c] = lit[c] or color; continue }
            if (draw) rays.add(Ray(from, dir, n, color, far, false))
            lit[c] = lit[c] or color
            when (k) {
                Lit.LAMP -> got[c] = got[c] or color
                Lit.MIRROR, Lit.GLASS -> {
                    if (k == Lit.GLASS) go(c, dir, color, far + n, way, draw)
                    go(c, if (way[c] == 0) dir xor 1 else 3 - dir, color, far + n, way, draw)
                }
                else -> { }
            }
            return
        }
    }
    val won get() = puzzle.lamps.all { got[it] == puzzle.color[it] }

    companion object { val DX = intArrayOf(0, 1, 0, -1); val DY = intArrayOf(-1, 0, 1, 0) }
}

/** Turning a mirror lays it the other way. Every lamp must get exactly its colour before the turns are used up. */
class LightGame(val puzzle: LightPuzzle) {
    val way = puzzle.start.copyOf()
    var turned = 0
        private set
    val left get() = puzzle.turns - turned
    var trace = LightTrace(puzzle).run(way, true)
        private set
    val won get() = trace.won
    val lost get() = !won && left <= 0

    fun turn(c: Int): Boolean {
        if (c !in puzzle.turnable || won || left <= 0) return false
        way[c] = 1 - way[c]; turned++
        trace = LightTrace(puzzle).run(way, true)
        return true
    }
    /** The mirrors to turn from here on, as few as there can be. */
    fun way(): List<Int>? = LightGen.fewest(puzzle, way, puzzle.turnable.size)

    fun keep(): Kept? = if (won || lost) null else mapOf("d" to turned, "w" to way.toList())
    fun resume(j: J) { Keep.ints(j["w"], way); turned = j["d"].int; trace = LightTrace(puzzle).run(way, true); require(!won && left > 0) }
    fun good(k: Kept): Boolean = LightGame(puzzle).also { it.resume(J(k)) }.let { g -> (g.way()?.size ?: 99) <= g.left }
}

object LightGen {
    /** The smallest set of mirrors that must be turned, or null when none of up to `most` does it. */
    fun fewest(p: LightPuzzle, way: IntArray, most: Int): List<Int>? {
        val now = way.copyOf()
        val t = LightTrace(p)
        val picked = ArrayList<Int>()
        fun pick(from: Int, left: Int): Boolean {
            if (left == 0) return t.run(now, false).won
            for (i in from..p.turnable.size - left) {
                val c = p.turnable[i]
                now[c] = 1 - now[c]; picked.add(c)
                if (pick(i + 1, left - 1)) return true
                now[c] = 1 - now[c]; picked.removeAt(picked.lastIndex)
            }
            return false
        }
        for (n in 0..minOf(most, p.turnable.size)) { picked.clear(); if (pick(0, n)) return picked.toList() }
        return null
    }

    fun make(cfg: LightCfg): LightPuzzle {
        for (attempt in 0 until 20000) return attempt(cfg, Rng(cfg.seed + attempt * 7919)) ?: continue
        error("no light level for seed ${cfg.seed}")
    }

    /** Mirrors are strewn about, the light is let in, and lamps are put where it arrives; then some mirrors are turned away. */
    fun attempt(cfg: LightCfg, rng: Rng): LightPuzzle? {
        val n = cfg.w * cfg.h
        val kind = Array(n) { Lit.NONE }; val color = IntArray(n); val dir = IntArray(n); val way = IntArray(n)
        val colors = rng.shuffle(mutableListOf(1, 2, 4))
        for (b in 0 until cfg.beams) {
            val d = rng.int(4)
            val c = when (d) { 0 -> (cfg.h - 1) * cfg.w + rng.int(cfg.w); 1 -> rng.int(cfg.h) * cfg.w; 2 -> rng.int(cfg.w); else -> rng.int(cfg.h) * cfg.w + cfg.w - 1 }
            if (kind[c] != Lit.NONE) return null
            kind[c] = Lit.SOURCE; color[c] = colors[b]; dir[c] = d
        }
        fun strew(what: Lit, count: Int) { var left = count; while (left > 0) { val c = rng.int(n); if (kind[c] == Lit.NONE) { kind[c] = what; way[c] = rng.int(2); left-- } } }
        strew(Lit.GLASS, cfg.split); strew(Lit.MIRROR, cfg.mirrors - cfg.split); strew(Lit.WALL, cfg.walls)
        val p = LightPuzzle(cfg, kind, color, dir, way, 0)
        // a lamp at the far end of every beam that gets one; crossings make mixed colours
        val t = LightTrace(p)
        val want = cfg.beams + cfg.split.coerceAtMost(2)
        repeat(want) { i ->
            t.run(way, true)
            val spots = ArrayList<Int>()
            for (r in t.rays) for (s in 1..r.len) {
                val c = r.a + (LightTrace.DX[r.dir] + LightTrace.DY[r.dir] * cfg.w) * s
                if (kind[c] == Lit.NONE && r.far + s >= 4 && r.far > 0) { val mixed = t.lit[c] !in intArrayOf(1, 2, 4); repeat(if (mixed && i == 0) 8 else if (r.out && s >= r.len - 1) 3 else 1) { spots.add(c) } }
            }
            if (spots.isEmpty()) return null
            val c = spots[rng.int(spots.size)]
            kind[c] = Lit.LAMP; color[c] = 7
        }
        t.run(way, true)
        for (c in 0 until n) if (kind[c] == Lit.LAMP) { if (t.got[c] == 0 || t.got[c] == 7) return null; color[c] = t.got[c] }
        // every colour is needed, and most mirrors are on the way of some light
        val used = (0 until n).filter { (kind[it] == Lit.MIRROR || kind[it] == Lit.GLASS) && t.lit[it] != 0 }
        if (used.size < cfg.mirrors * 3 / 5) return null
        if ((0 until n).filter { kind[it] == Lit.LAMP }.fold(0) { a, c -> a or color[c] } != colors.take(cfg.beams).sum()) return null
        val start = way.copyOf()
        for (c in rng.shuffle(used.toMutableList()).take(cfg.turns + 1 + rng.int(2))) start[c] = 1 - start[c]
        for (c in 0 until n) if (kind[c] == Lit.MIRROR && c !in used) start[c] = rng.int(2)
        val q = LightPuzzle(cfg, kind, color, dir, start, 0)
        val s = LightTrace(q).run(start, false)
        if (q.lamps.count { s.got[it] == color[it] } > 1) return null
        val least = fewest(q, start, cfg.turns + 2)?.size ?: return null
        return if (least < cfg.turns) null else LightPuzzle(cfg, kind, color, dir, start, least)
    }
}
