package com.pugroups.charara.logic

import kotlin.math.abs
import kotlin.math.sqrt

/** The size of a tilting level: the board in cells, `walls` in hundredths of the edges, `holes`, `keys` that open the goal, how long the way must be, and how many balls there are. */
class TiltCfg(val w: Int, val h: Int, val walls: Int, val holes: Int, val keys: Int, val far: Int, val balls: Int, val seed: Int) {
    companion object {
        val COUNT = GameBoards.TILT.size
        fun of(ref: Int): TiltCfg { val r = ref.coerceIn(0, COUNT - 1); return plan(GameBoards.hard(r), GameBoards.TILT[r]) }

        /** `k` is how hard, 0 to 47. */
        fun plan(k: Int, seed: Int): TiltCfg = TiltCfg(if (k < 6) 5 else if (k < 20) 6 else 7, if (k < 6) 7 else if (k < 20) 8 else 10, 26 + k * 14 / 47, 2 + k * 14 / 47, if (k < 8) 0 else if (k < 20) 1 else if (k < 36) 2 else 3,
            6 + k * 12 / 47, if (k < 10) 5 else if (k < 30) 4 else 3, seed)
    }
}

/** `right[c]`, `down[c]`: a wall on the right of cell c, below it. `way` leads from the start over all keys to the goal. */
class TiltPuzzle(val cfg: TiltCfg, val right: BooleanArray, val down: BooleanArray, val hole: BooleanArray, val start: Int, val goal: Int, val keys: List<Int>, val way: List<Int>)

/** A ball rolls where the board leans. One unit is a cell, y goes down. It is stepped 120 times a second, so it runs alike on every phone. */
class TiltGame(val puzzle: TiltPuzzle) {
    private val w = puzzle.cfg.w
    private val h = puzzle.cfg.h
    var x = 0f; var y = 0f; var vx = 0f; var vy = 0f
        private set
    var balls = puzzle.cfg.balls
        private set
    val got = BooleanArray(puzzle.keys.size)
    /** The cell of the hole into which it fell last, or -1. */
    var fell = -1
        private set
    /** How hard it hit a wall at the last step. */
    var knock = 0f
        private set
    var won = false
        private set
    val lost get() = !won && balls <= 0
    /** After a fall it starts again at the last key, or at the start. */
    private var home = puzzle.start
    init { place() }
    fun place() { x = home % w + 0.5f; y = home / w + 0.5f; vx = 0f; vy = 0f; fell = -1 }
    val open get() = got.all { it }

    /** Kept between the rolls: where it starts again, what it has got, and the balls. */
    fun keep(): Kept? = if (won || lost) null else mapOf("d" to (puzzle.cfg.balls - balls) + got.count { it }, "b" to balls, "k" to Keep.bits(got), "h" to home)
    fun resume(j: J) { balls = j["b"].int; home = j["h"].int; Keep.bits(j["k"], got); require(balls in 1..puzzle.cfg.balls && (home == puzzle.start || home in puzzle.keys)); place() }

    fun wall(c: Int, d: Int): Boolean = when (d) { 0 -> c < w || puzzle.down[c - w]; 1 -> c % w == w - 1 || puzzle.right[c]; 2 -> c / w == h - 1 || puzzle.down[c]; else -> c % w == 0 || puzzle.right[c - 1] }

    /** One step with the board leaning by (ax, ay), each -1 to 1. */
    fun step(ax: Float, ay: Float) {
        knock = 0f
        if (won || fell >= 0 || balls <= 0) return
        vx += ax * G * DT; vy += ay * G * DT
        val drag = 1f - 0.9f * DT
        vx *= drag; vy *= drag
        x += vx * DT; y += vy * DT
        val cx = x.toInt().coerceIn(0, w - 1); val cy = y.toInt().coerceIn(0, h - 1)
        // the walls round the cells near the ball are bars of some thickness
        for (oy in cy - 1..cy + 1) for (ox in cx - 1..cx + 1) {
            if (ox < 0 || oy < 0 || ox >= w || oy >= h) continue
            val c = oy * w + ox
            if (wall(c, 1)) bar(ox + 1f - T, oy - T, ox + 1f + T, oy + 1f + T)
            if (wall(c, 2)) bar(ox - T, oy + 1f - T, ox + 1f + T, oy + 1f + T)
            if (ox == 0) bar(-T, oy - T, T, oy + 1f + T)
            if (oy == 0) bar(ox - T, -T, ox + 1f + T, T)
        }
        val c = y.toInt().coerceIn(0, h - 1) * w + x.toInt().coerceIn(0, w - 1)
        val mx = c % w + 0.5f; val my = c / w + 0.5f; val q = (x - mx) * (x - mx) + (y - my) * (y - my)
        if (puzzle.hole[c]) {
            if (q < HOLE * HOLE) { fell = c; balls--; return }
        } else {
            val k = puzzle.keys.indexOf(c)
            if (k >= 0 && !got[k] && q < 0.16f) { got[k] = true; home = c }
            if (c == puzzle.goal && open && q < 0.09f) { won = true; vx = 0f; vy = 0f }
        }
    }
    private fun bar(x0: Float, y0: Float, x1: Float, y1: Float) {
        val px = x.coerceIn(x0, x1); val py = y.coerceIn(y0, y1)
        var nx = x - px; var ny = y - py
        val d = sqrt(nx * nx + ny * ny)
        if (d >= R || d < 1e-5f) return
        nx /= d; ny /= d
        x = px + nx * R; y = py + ny * R
        val v = vx * nx + vy * ny
        if (v < 0f) { vx -= nx * v * 1.35f; vy -= ny * v * 1.35f; knock = maxOf(knock, -v) }
    }

    companion object {
        const val DT = 1f / 120f
        const val R = 0.27f
        const val HOLE = 0.31f
        /** Half the thickness of a wall. */
        const val T = 0.07f
        private const val G = 13f
    }
}

object Tilts {
    private val DX = intArrayOf(0, 1, 0, -1)
    private val DY = intArrayOf(-1, 0, 1, 0)

    fun make(cfg: TiltCfg): TiltPuzzle {
        for (attempt in 0 until 5000) return attempt(cfg, Rng(cfg.seed + attempt * 7919)) ?: continue
        error("no tilting level for seed ${cfg.seed}")
    }

    fun attempt(cfg: TiltCfg, rng: Rng): TiltPuzzle? {
        val w = cfg.w; val h = cfg.h; val n = w * h
        val right = BooleanArray(n) { rng.int(100) < cfg.walls }; val down = BooleanArray(n) { rng.int(100) < cfg.walls }
        val start = (h - 1) * w + rng.int(w); val goal = rng.int(w)
        val hole = BooleanArray(n)
        var left = cfg.holes; var tries = 0
        while (left > 0) { if (tries++ > 300) return null; val c = rng.int(n); if (hole[c] || c == start || c == goal) continue; if ((0..3).any { d -> val x = start % w + DX[d]; val y = start / w + DY[d]; x in 0 until w && y in 0 until h && y * w + x == c }) continue; hole[c] = true; left-- }
        fun shut(c: Int, d: Int) = when (d) { 0 -> c < w || down[c - w]; 1 -> c % w == w - 1 || right[c]; 2 -> c / w == h - 1 || down[c]; else -> c % w == 0 || right[c - 1] }
        fun path(a: Int, b: Int): List<Int>? { val from = IntArray(n) { -2 }; from[a] = -1; val q = ArrayDeque<Int>(); q.add(a)
            while (q.isNotEmpty()) { val c = q.removeFirst(); if (c == b) { val r = ArrayList<Int>(); var x = c; while (x >= 0) { r.add(x); x = from[x] }; return r.reversed() }; for (d in 0..3) if (!shut(c, d)) { val t = c + DX[d] + DY[d] * w; if (from[t] == -2 && !hole[t]) { from[t] = c; q.add(t) } } }
            return null }
        val keys = ArrayList<Int>()
        while (keys.size < cfg.keys) { val c = rng.int(n); if (c != start && c != goal && !hole[c] && c !in keys && keys.all { abs(it % w - c % w) + abs(it / w - c / w) > 2 } && abs(start % w - c % w) + abs(start / w - c / w) > 2) keys.add(c) else if (tries++ > 600) return null }
        // the keys in the order in which they come nearest
        val way = arrayListOf(start); val rest = keys.toMutableList(); var at = start
        while (rest.isNotEmpty()) { val p = rest.mapNotNull { path(at, it) }.minByOrNull { it.size } ?: return null; if (rest.any { path(at, it) == null }) return null; way.addAll(p.drop(1)); at = p.last(); rest.remove(at) }
        way.addAll((path(at, goal) ?: return null).drop(1))
        if (way.size - 1 < cfg.far || (cfg.keys == 0 && way.size - 1 > cfg.far * 2)) return null
        // most holes lie beside the way, otherwise they frighten nobody
        val near = (0 until n).count { c -> hole[c] && (0..3).any { d -> !shut(c, d) && (c + DX[d] + DY[d] * w) in way } }
        if (near < cfg.holes * 2 / 5) return null
        return TiltPuzzle(cfg, right, down, hole, start, goal, keys, way)
    }

    /** A careful hand that leads the ball from cell to cell: shows that the level can be done. Returns the seconds it took, or -1. */
    fun drive(p: TiltPuzzle): Float {
        val g = TiltGame(p); var i = 0; var n = 0
        while (!g.won && g.fell < 0 && n++ < 120 * 240) {
            val t = p.way[i]; val ex = t % p.cfg.w + 0.5f - g.x; val ey = t / p.cfg.w + 0.5f - g.y
            if (abs(ex) < 0.1f && abs(ey) < 0.1f && i < p.way.size - 1) { i++; continue }
            g.step((ex * 2.2f - g.vx * 0.55f).coerceIn(-1f, 1f) * 0.5f, (ey * 2.2f - g.vy * 0.55f).coerceIn(-1f, 1f) * 0.5f)
        }
        return if (g.won) n / 120f else -1f
    }
}
