package com.pugroups.charara.logic

/**
 * A puzzle that belongs to one country alone. What it is made of is an array of numbers, and a move is a number: so one game, one way to keep it and one search do for
 * all of them. `way` leads from the start to the end.
 */
abstract class Land {
    abstract val start: IntArray
    abstract val way: List<Int>
    /** How many moves there are, or how many mistakes may be made ([strikes]). */
    abstract val budget: Int
    /** Only wrong moves count. */
    open val strikes get() = false
    /** The state after move m, or null when it cannot be made (with [strikes]: when it is wrong). */
    abstract fun step(s: IntArray, m: Int): IntArray?
    abstract fun done(s: IntArray): Boolean
    /** The moves to try in the search. */
    open fun moves(s: IntArray): List<Int> = emptyList()
    /** With [strikes]: whether a refused move is a mistake, not just one that makes no sense. */
    open fun wrong(s: IntArray, m: Int) = false
    /** What leads to the end from s, or null. */
    open fun rest(s: IntArray): List<Int>? = search(s, 60000)

    /** What takes move m back, or null. Needed where the search would be too long. */
    open fun undo(m: Int): List<Int>? = null

    fun search(from: IntArray, most: Int): List<Int>? {
        if (done(from)) return emptyList()
        val states = ArrayList<IntArray>(); val back = ArrayList<Int>(); val by = ArrayList<Int>(); val seen = HashSet<String>()
        fun key(s: IntArray) = String(CharArray(s.size) { (s[it] + 9).toChar() })
        states.add(from); back.add(-1); by.add(-1); seen.add(key(from))
        var i = 0
        while (i < states.size && states.size < most) {
            val s = states[i]
            for (m in moves(s)) { val n = step(s, m) ?: continue
                if (!seen.add(key(n))) continue
                states.add(n); back.add(i); by.add(m)
                if (done(n)) { val out = ArrayList<Int>(); var k = states.size - 1; while (k > 0) { out.add(by[k]); k = back[k] }; return out.reversed() } }
            i++
        }
        return null
    }
}

/** A puzzle with one answer that is found by thinking: each field gets its value, and a wrong one is a mistake. A move is field * 32 + value. */
abstract class SetLand(val answer: IntArray, given: BooleanArray, final override val budget: Int) : Land() {
    final override val start = IntArray(answer.size) { if (given[it]) answer[it] else -1 }
    final override val strikes get() = true
    final override val way = answer.indices.filter { start[it] < 0 }.map { it * 32 + answer[it] }
    override fun step(s: IntArray, m: Int): IntArray? = if (m / 32 in answer.indices && s[m / 32] < 0 && answer[m / 32] == m % 32) s.copyOf().also { it[m / 32] = m % 32 } else null
    override fun wrong(s: IntArray, m: Int) = m / 32 in answer.indices && s[m / 32] < 0
    override fun done(s: IntArray) = s.none { it < 0 }
    override fun rest(s: IntArray) = answer.indices.filter { s[it] < 0 }.map { it * 32 + answer[it] }
}

class LandGame(val land: Land) {
    var s: IntArray = land.start
        private set
    /** Moves made, or mistakes. */
    var used = 0
        private set
    private val past = ArrayList<Int>()
    val left get() = land.budget - used
    val won get() = land.done(s)
    val lost get() = !won && left <= 0

    /** Returns 1 when it was made, 0 when nothing happened, -1 when it was a mistake. */
    fun play(m: Int, free: Boolean = false): Int {
        if (won || lost) return 0
        val n = land.step(s, m)
        if (n == null) { if (land.strikes && land.wrong(s, m)) { used++; return -1 }; return 0 }
        s = n; past.add(m)
        // four turns of one pin are none
        if (land.undo(m) != null && past.size > 3 && past.takeLast(4).all { it == m }) repeat(4) { past.removeAt(past.size - 1) }
        if (!land.strikes && !free) used++
        return 1
    }
    fun rest(): List<Int>? = land.rest(s) ?: if (past.isEmpty() || past.any { land.undo(it) == null }) null else past.reversed().flatMap { land.undo(it)!! } + land.way
    fun keep(): Kept? = if (won || lost) null else mapOf("d" to used + (if (land.strikes) s.indices.count { it < land.start.size && s[it] != land.start[it] } else 0), "n" to used, "s" to s.toList(), "m" to past.toList())
    fun resume(j: J) { s = j["s"].list.map { it.int }.toIntArray(); used = j["n"].int; past.clear(); past.addAll(j["m"].list.map { it.int }); require(used in 0 until land.budget && (s.size == land.start.size || land.start.size < 2) && !won) }
    fun good(k: Kept): Boolean { val g = LandGame(land); g.resume(J(k)); val r = g.rest() ?: return false; return land.strikes || r.size <= g.left }
}

/** All the puzzles that belong to one country; `ref` 0, 1, 2: easy, harder, hard. */
object Lands {
    const val EACH = 3
    /** How many seeds had to be thrown away before the right one: found once, so that no phone has to look for them again. */
    private val FOUND: Map<String, Int> = mapOf("noria2" to 36, "nets1" to 2155, "nets2" to 116, "train2" to 44, "incense2" to 264, "trucks0" to 154, "trucks1" to 72, "trucks2" to 338, "mill2" to 212)
    var LOUD = false
    private val made = HashMap<Int, Land>()
    fun has(t: LevelType) = t.ordinal >= LevelType.CARVE.ordinal && !Live.has(t)
    fun of(t: LevelType, ref: Int): Land = made.getOrPut(t.ordinal * 10 + ref) { make(t, ref.coerceIn(0, EACH - 1)) }
    /** Tries one seed after the other until one fits. */
    fun <T> first(t: LevelType, ref: Int, f: (Rng) -> T?): T { for (n in (FOUND[t.key + ref] ?: 0) until 200000) return f(Rng(4000 + t.ordinal * 977 + ref * 131 + n * 7919))?.also { if (LOUD && n > 20) println("FOUND \"${t.key}$ref\" to $n,") } ?: continue; error("no board for $t $ref") }

    private fun make(t: LevelType, k: Int): Land = when (t) {
        LevelType.CARVE -> CarveLand.make(k)
        LevelType.GORGE -> GorgeLand.make(k)
        LevelType.PYRAMID -> PyramidLand.make(k)
        LevelType.NORIA -> NoriaLand.make(k)
        LevelType.NETS -> NetsLand.make(k)
        LevelType.SHIBAM -> ShibamLand.make(k)
        LevelType.VATS -> VatsLand.make(k)
        LevelType.DOMES -> DomesLand.make(k)
        LevelType.LANES -> LanesLand.make(k)
        LevelType.TRAIN -> TrainLand.make(k)
        LevelType.COLUMNS -> DrumsLand.make(k)
        LevelType.PETRA -> PetraLand.make(k)
        LevelType.SPHERES -> SpheresLand.make(k)
        LevelType.PEARLS -> PearlsLand.make(k)
        LevelType.FALAJ -> FalajLand.make(k)
        LevelType.INCENSE -> IncenseLand.make(k)
        LevelType.SALT -> SaltLand.make(k)
        LevelType.PERFUME -> PerfumeLand.make(k)
        LevelType.MOSAIC -> MosaicLand.make(k)
        LevelType.TRUCKS -> TrucksLand.make(k)
        LevelType.TERRACES -> TerracesLand.make(k)
        LevelType.FERRY -> FerryLand.make(k)
        LevelType.MILL -> MillLand.make(k)
        LevelType.OASIS -> OasisLand.make(k)
        else -> error("$t is no game of a country")
    }
}
