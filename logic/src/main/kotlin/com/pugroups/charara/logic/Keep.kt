package com.pugroups.charara.logic

/** The progress inside a level, as plain values that [Json] can write. An empty one means that nothing was done yet. */
typealias Kept = Map<String, Any?>

/**
 * The states a level went through, kept while it is played. Only states that need no bought place belong here, as bought places are
 * not kept. When a heart was lost the level goes on from the last state it can still be won from ([best]), not from a dead end.
 */
class Trail {
    private val all = ArrayList<Kept>()

    fun clear() = all.clear()
    fun add(k: Kept?) { if (k != null) all.add(k) }
    fun last(): Kept = all.lastOrNull() ?: emptyMap()

    /** Forgets the states deeper than `depth` (their "d"), after steps were taken back. */
    fun cut(depth: Int) { while (all.isNotEmpty() && (all.last()["d"] as Int) > depth) all.removeAt(all.lastIndex) }

    /** The latest state that is `good`. From a good state on only later ones can be bad, so halving finds it. */
    fun best(good: (Kept) -> Boolean): Kept {
        if (all.isEmpty()) return emptyMap()
        if (good(all.last())) return all.last()
        var lo = -1
        var hi = all.lastIndex
        while (hi - lo > 1) { val m = (lo + hi) / 2; if (good(all[m])) lo = m else hi = m }
        return if (lo < 0) emptyMap() else all[lo]
    }
}

object Keep {
    /** Raise it when the rules or the generators change, so that progress kept by an older version is not read. */
    private const val VERSION = 1

    fun bits(b: BooleanArray): String = String(CharArray(b.size) { if (b[it]) '1' else '0' })
    fun bits(j: J, into: BooleanArray) {
        val s = j.str
        require(s.length == into.size) { "another board" }
        for (i in into.indices) into[i] = s[i] == '1'
    }
    fun ints(j: J): List<Int> = j.list.map { it.int }
    fun ints(j: J, into: IntArray) {
        val l = ints(j)
        require(l.size == into.size) { "another board" }
        for (i in into.indices) into[i] = l[i]
    }

    /** What the board of a level is made of: progress kept on another board under the same name is thrown away. */
    fun mark(level: Level, d: GameData): Int {
        val p = d.puzzles
        val r = level.ref
        val made: List<Any?> = when (level.type) {
            LevelType.HIDDEN -> d.hidden[r].let { h -> listOf(h.theme, h.seed) + h.targets.map { it.id } }
            LevelType.WORDS -> d.words[r].let { w -> w.letters + w.words.map { it.w } }
            LevelType.RIDDLE -> d.quiz[r].riddles.map { it.q + it.a }
            LevelType.TRIVIA -> d.trivia[r].qs.map { it.q + it.opts }
            LevelType.WATER, LevelType.NUTS -> (if (level.type == LevelType.WATER) p.water[r] else p.nuts[r]).let { listOf(it.colors, it.cap, it.empties, it.seed, it.scramble) }
            LevelType.RECTS -> p.rects[r].let { listOf(it.w, it.h, it.seed, it.maxArea) }
            LevelType.ARROWS -> p.arrows[r].let { listOf(it.w, it.h, it.seed, it.fill, it.minLen, it.maxLen) }
            LevelType.BLOCKS -> p.blocks[r].let { listOf(it.target, it.seed, it.prefill) }
            LevelType.PICS -> p.pics[r].let { c -> listOf(c.w, c.h, c.seed) + c.words.map { it.word } }
            LevelType.PROVERB -> p.proverbs[r].let { c -> listOf(c.w, c.h, c.seed) + c.words }
            LevelType.BUS -> BusCfg.of(r).let { listOf(it.w, it.h, it.buses, it.colors, it.slots, it.mix, it.seed) }
            LevelType.RINGS -> RingCfg.of(r).let { listOf(it.w, it.h, it.count, it.stubs, it.seed, it.pick) }
            LevelType.PLANKS -> PlankCfg.of(r).let { listOf(it.planks, it.spare, it.seed, it.pick) }
            LevelType.BANDS -> BandCfg.of(r).let { listOf(it.w, it.h, it.count, it.colors, it.loose, it.seed, BandCfg.ROOM) }
            LevelType.CUBES -> CubeCfg.of(r).let { listOf(it.w, it.h, it.d, it.shape, it.seed) }
            LevelType.WOOL -> WoolCfg.of(r).let { listOf(it.shape, it.seed, WoolCfg.PEGS) }
            LevelType.TILES -> TileCfg.of(r).let { listOf(it.w, it.h, it.layers, it.count, it.kinds, it.loose, it.shape, it.seed, TileCfg.ROOM) }
            LevelType.GOODS -> GoodsCfg.of(r).let { listOf(it.cols, it.shelves, it.kinds, it.threes, it.free, it.shut, it.spare, it.seed) }
            LevelType.LIGHT -> LightCfg.of(r).let { listOf(it.w, it.h, it.beams, it.mirrors, it.split, it.walls, it.spare, it.seed) }
            LevelType.CANAL -> CanalCfg.of(r).let { listOf(it.w, it.h, it.springs, it.holes, it.fixed, it.spare, it.seed) }
            LevelType.LOOM -> LoomCfg.of(r).let { listOf(it.w, it.h, it.colors, it.mirror, it.spare, it.seed) }
            LevelType.LOCK -> LockCfg.of(r).let { listOf(it.rings, it.steps, it.links, it.least, it.spare, it.seed) }
            LevelType.COGS -> CogCfg.of(r).let { listOf(it.w, it.h, it.chain, it.ends, it.more, it.pegs, it.turning, it.spare, it.seed) }
            LevelType.FLOOR -> FloorCfg.of(r).let { listOf(it.w, it.h, it.rolls, it.spare, it.seed) }
            LevelType.POT -> PotCfg.of(r).let { listOf(it.n, it.rows, it.big, it.fast, it.bands, it.spare, it.seed) }
            LevelType.TOWER -> TowerCfg.of(r).let { listOf(it.n, it.rows, it.colors, it.gaps, it.more, it.spare, it.seed) }
            LevelType.SAND -> SandCfg.of(r).let { listOf(it.colors, it.rocks, it.grey, it.cross, it.need, it.seed) }
            LevelType.PORT -> PortCfg.of(r).let { listOf(it.half, it.high, it.piles, it.boxes, it.heavy, it.lean, it.spare, it.seed) }
            LevelType.HEAP -> HeapCfg.of(r).let { listOf(it.kinds, it.threes, it.mix, it.tray, it.seed) }
            LevelType.TILT -> TiltCfg.of(r).let { listOf(it.w, it.h, it.walls, it.holes, it.keys, it.far, it.balls, it.seed) }
            LevelType.BRIDGE -> BridgeCfg.of(r).let { listOf(it.gap, it.up, it.down, it.rock, it.load, it.spare, it.tries, it.seed) }
            LevelType.SHADE -> ShadeCfg.of(r).let { listOf(it.w, it.d, it.h, it.shut, it.spare, it.seed) }
            else -> if (Lands.has(level.type)) Lands.of(level.type, r).let { it.start.toList() + it.way + it.budget } else if (Live.has(level.type)) listOf(r) else emptyList()
        }
        return (made.joinToString("|") + "#" + level.type.name + VERSION).hashCode()
    }
}
