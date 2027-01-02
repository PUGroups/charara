package com.pugroups.charara.logic

/** The size of a tower level: `n` tiles round the tower, `rows` above each other, the colours of their edges, how many tiles are missing, tiles that fit nowhere, and spare moves. */
class TowerCfg(val n: Int, val rows: Int, val colors: Int, val gaps: Int, val more: Int, val spare: Int, val seed: Int) {
    companion object {
        val COUNT = GameBoards.TOWER.size
        fun of(ref: Int): TowerCfg { val r = ref.coerceIn(0, COUNT - 1); return plan(GameBoards.hard(r), GameBoards.TOWER[r]) }

        /** `k` is how hard, 0 to 47. */
        fun plan(k: Int, seed: Int): TowerCfg = TowerCfg(if (k < 6) 6 else if (k < 20) 7 else 8, if (k < 5) 3 else if (k < 26) 4 else 5, if (k < 12) 6 else if (k < 30) 5 else 4,
            4 + k * 10 / 47, if (k < 10) 0 else if (k < 30) 1 else 2, if (k < 8) 6 else if (k < 20) 5 else if (k < 36) 4 else 3, seed)
    }
}

/** A tile with the colours of its four edges: up, right, down, left. */
class Glaze(val up: Int, val right: Int, val down: Int, val left: Int)

/** `wall[row * n + x]` is the tile that is there from the start, or null; x goes to the right, row 0 is the top. `right[i]`: the cell where tile i of the tray belongs (-1: none). */
class TowerPuzzle(val cfg: TowerCfg, val wall: Array<Glaze?>, val tray: List<Glaze>, val right: IntArray) {
    val gaps = wall.count { it == null }
    val moves = gaps + cfg.spare
}

/** Tiles go into the gaps of a round tower; where two tiles touch, the colours must be the same. Taking a tile out again is free. */
class TowerGame(val puzzle: TowerPuzzle) {
    private val n = puzzle.cfg.n
    private val rows = puzzle.cfg.rows
    /** In which cell each tile of the tray sits (-1: it lies in the tray). */
    val on = IntArray(puzzle.tray.size) { -1 }
    val pinned = BooleanArray(puzzle.tray.size)
    private val at = puzzle.wall.copyOf()
    var moved = 0
        private set
    val left get() = puzzle.moves - moved
    val empty get() = at.count { it == null }
    val won get() = empty == 0
    val lost get() = !won && left <= 0

    fun tile(c: Int): Glaze? = at[c]
    fun who(c: Int): Int = on.indexOf(c)
    /** Does tile `g` go with all that touches cell c? */
    fun fits(g: Glaze, c: Int): Boolean {
        val x = c % n; val y = c / n
        fun t(dx: Int, dy: Int): Glaze? = if (y + dy < 0 || y + dy >= rows) null else at[(y + dy) * n + (x + dx + n) % n]
        if (y == 0 && g.up != EDGE || y > 0 && g.up == EDGE || y == rows - 1 && g.down != EDGE || y < rows - 1 && g.down == EDGE) return false
        return (t(0, -1)?.down ?: g.up) == g.up && (t(0, 1)?.up ?: g.down) == g.down && (t(-1, 0)?.right ?: g.left) == g.left && (t(1, 0)?.left ?: g.right) == g.right
    }
    fun can(i: Int, c: Int) = !pinned[i] && at[c] == null && on[i] != c && fits(puzzle.tray[i], c)

    fun put(i: Int, c: Int): Boolean {
        if (won || left <= 0 || pinned[i]) return false
        if (c >= 0) { if (at[c] != null) return false; val was = on[i]; if (was >= 0) at[was] = null; if (!fits(puzzle.tray[i], c)) { if (was >= 0) at[was] = puzzle.tray[i]; return false } } else if (on[i] >= 0) at[on[i]] = null
        on[i] = c
        if (c >= 0) { at[c] = puzzle.tray[i]; moved++ }
        return true
    }
    /** Sets one more tile where it belongs, takes out what does not go with it, and fixes it. Costs no move. Returns the tile, or -1. */
    fun help(): Int {
        val i = on.indices.firstOrNull { puzzle.right[it] >= 0 && !pinned[it] && on[it] != puzzle.right[it] } ?: return -1
        val c = puzzle.right[i]
        if (on[i] >= 0) { at[on[i]] = null; on[i] = -1 }
        val w = who(c); if (w >= 0) { on[w] = -1; at[c] = null }
        // the neighbours that are in the wrong place and do not fit
        for (k in on.indices) if (on[k] >= 0 && on[k] != puzzle.right[k]) { val o = on[k]; at[o] = null; if (fits(puzzle.tray[i], c)) { at[c] = puzzle.tray[i]; val ok = fits(puzzle.tray[k], o); at[c] = null; if (ok) at[o] = puzzle.tray[k] else on[k] = -1 } else on[k] = -1 }
        on[i] = c; at[c] = puzzle.tray[i]; pinned[i] = true
        return i
    }
    fun keep(): Kept? = if (won || lost) null else mapOf("o" to on.toList(), "d" to moved, "p" to Keep.bits(pinned))
    fun resume(j: J) {
        Keep.ints(j["o"], on); Keep.bits(j["p"], pinned); moved = j["d"].int
        for (i in on.indices) if (on[i] >= 0) { require(at[on[i]] == null && fits(puzzle.tray[i], on[i])); at[on[i]] = puzzle.tray[i] }
        require(!won && left > 0)
    }
    fun good(k: Kept): Boolean = TowerGame(puzzle).also { it.resume(J(k)) }.let { g -> g.on.indices.count { puzzle.right[it] >= 0 && g.on[it] != puzzle.right[it] } <= g.left }

    /** The colour of the upper and the lower rim of the tower. */
    companion object { const val EDGE = 9 }
}

object Towers {
    fun make(cfg: TowerCfg): TowerPuzzle {
        for (attempt in 0 until 400) return attempt(cfg, Rng(cfg.seed + attempt * 7919)) ?: continue
        error("no tower level for seed ${cfg.seed}")
    }

    fun attempt(cfg: TowerCfg, rng: Rng): TowerPuzzle? {
        val n = cfg.n; val rows = cfg.rows
        val side = IntArray(n * rows) { rng.int(cfg.colors) }          // the edge to the right of each cell
        val down = IntArray(n * rows) { if (it / n == rows - 1) TowerGame.EDGE else rng.int(cfg.colors) }
        val all = Array(n * rows) { c -> Glaze(if (c < n) TowerGame.EDGE else down[c - n], side[c], down[c], side[c / n * n + (c % n + n - 1) % n]) }
        // not two tiles that are quite the same
        val seen = HashSet<Int>()
        for (g in all) if (!seen.add(((g.up * 10 + g.right) * 10 + g.down) * 10 + g.left)) return null
        // the gaps hang together, so that one tile decides about the next
        val out = LinkedHashSet<Int>()
        out.add(rng.int(n * rows))
        while (out.size < cfg.gaps) {
            val c = out.elementAt(rng.int(out.size)); val x = c % n; val y = c / n
            val t = when (rng.int(4)) { 0 -> if (y > 0) c - n else -1; 1 -> y * n + (x + 1) % n; 2 -> if (y < rows - 1) c + n else -1; else -> y * n + (x + n - 1) % n }
            if (t >= 0) out.add(t)
        }
        val loose = ArrayList<Pair<Glaze, Int>>()
        for (c in out) loose.add(all[c] to c)
        for (i in 0 until cfg.more) {
            val g = all[out.elementAt(rng.int(out.size))]
            val t = Glaze(g.up, rng.int(cfg.colors), g.down, rng.int(cfg.colors))
            if (!seen.add(((t.up * 10 + t.right) * 10 + t.down) * 10 + t.left)) return null
            loose.add(t to -1)
        }
        rng.shuffle(loose)
        return TowerPuzzle(cfg, Array(n * rows) { if (it in out) null else all[it] }, loose.map { it.first }, IntArray(loose.size) { loose[it].second })
    }
}
