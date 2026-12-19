package com.pugroups.charara.logic

import kotlin.math.hypot
import kotlin.math.max

/** What the player does in the attic. Time is in milliseconds and comes from the caller. */
sealed class AtticIntent {
    /** A tap on scene point (x, y); k is the view scale (taps get a bigger reach when the scene is drawn small). */
    class Tap(val x: Double, val y: Double, val k: Double = 1.0) : AtticIntent()
    class Place(val peg: Int, val r: Int) : AtticIntent()
    class Word(val word: String, val now: Long) : AtticIntent()
    /** scope "gears", "lock" or anything else; i = the riddle to reveal a letter of (-1 for the first open one). */
    class Hint(val scope: String, val i: Int, val now: Long) : AtticIntent()
}

/** What happened, for the view to react to. */
sealed class AtticEvent {
    class Found(val id: String, val kind: String, val letter: String?, val left: Int) : AtticEvent()
    object AllFound : AtticEvent()
    class Hot(val id: String, val ok: Boolean, val why: String) : AtticEvent()
    class Miss(val x: Double, val y: Double) : AtticEvent()
    class Placed(val peg: Int, val r: Int, val res: GearResult) : AtticEvent()
    object Machine : AtticEvent()
    object NoPower : AtticEvent()
    /** A word on the lock: r is "solved", "again", "wrong" or "short". */
    class Word(val r: String, val i: Int) : AtticEvent()
    object Open : AtticEvent()
    class Cool(val ms: Long) : AtticEvent()
    class HintGear(val peg: Int, val r: Int) : AtticEvent()
    class HintLetter(val i: Int, val n: Int) : AtticEvent()
    class HintItem(val id: String, val x: Double, val y: Double) : AtticEvent()
    object HintMachine : AtticEvent()
    object HintDoor : AtticEvent()
    object NoHint : AtticEvent()
}

class AtticState(val seed: Int, pegs: Int, riddles: Int, var t0: Long) {
    val found = ArrayList<String>()
    val placed = IntArray(pegs)
    var machine = false
    val lock = LockState(riddles)
    var open = false
    var hintAt = -1_000_000_000L
    var hints = 0
    var misses = 0
    var t1 = 0L
}

class AtticStats(val ms: Long, val hints: Int, val misses: Int, val stars: Int)

class Objective(val t: String, val left: Int = 0)

/** The attic level: find the lost gears and tags, build the gear chain that powers the machine, then answer the riddles on its lock. */
object AtticGame {
    const val VERSION = 1
    const val HINT_COOLDOWN = 20000L

    fun create(d: AtticData, seed: Int, now: Long = 0): AtticState = AtticState(seed, d.board.pegs.size, d.riddles.size, now)

    fun item(d: AtticData, id: String): AtticItem? = d.items.firstOrNull { it.id == id }
    fun has(state: AtticState, id: String) = state.found.contains(id)
    fun gears(d: AtticData): List<AtticItem> = d.items.filter { it.kind == "gear" }

    /** Radii of the gears picked up so far. */
    fun gearsFound(d: AtticData, state: AtticState): List<Int> = gears(d).filter { has(state, it.id) }.map { it.r }

    /** The wheel: eight tags in fixed order; `have` says which letters are known yet. */
    fun wheelLetters(d: AtticData): List<String> = d.items.filter { it.kind == "tag" }.map { it.letter ?: "" }
    fun wheelHave(d: AtticData, state: AtticState): List<Boolean> = d.items.filter { it.kind == "tag" }.map { has(state, it.id) }

    fun unfound(d: AtticData, state: AtticState): List<AtticItem> = d.items.filter { !has(state, it.id) }

    /** What the player should do next: "find", "machine", "lock" or "done". */
    fun objective(d: AtticData, state: AtticState): Objective {
        if (state.open) return Objective("done")
        val left = unfound(d, state)
        val gearsLeft = left.count { it.kind == "gear" }
        val tagsLeft = left.size - gearsLeft
        if (!state.machine) return if (gearsLeft == 0) Objective("machine") else Objective("find", left.size)
        return if (tagsLeft == 0) Objective("lock", Lock.left(state.lock)) else Objective("find", tagsLeft)
    }

    fun stats(state: AtticState): AtticStats {
        val stars = if (state.hints <= 2 && state.misses <= 10) 3 else if (state.hints <= 5 && state.misses <= 25) 2 else 1
        return AtticStats(max(0L, state.t1 - state.t0), state.hints, state.misses, stars)
    }

    fun dispatch(d: AtticData, state: AtticState, it: AtticIntent): List<AtticEvent> {
        val ev = ArrayList<AtticEvent>()
        val B = d.board
        when (it) {
            is AtticIntent.Tap -> {
                val lim = max(44.0, 34.0 / (if (it.k == 0.0) 1.0 else it.k))
                var best: AtticItem? = null
                var bd = 1e9
                for (m in d.items) {
                    if (has(state, m.id)) continue
                    val dist = hypot(m.x - it.x, m.y - it.y)
                    if (dist < lim && dist < bd) { bd = dist; best = m }
                }
                if (best != null) {
                    state.found.add(best.id)
                    ev.add(AtticEvent.Found(best.id, best.kind, best.letter, unfound(d, state).size))
                    if (unfound(d, state).isEmpty()) ev.add(AtticEvent.AllFound)
                    return ev
                }
                if (d.machine.contains(it.x, it.y)) {
                    ev.add(AtticEvent.Hot("machine", gearsFound(d, state).isNotEmpty() || state.machine, "nogear"))
                    return ev
                }
                if (d.door.contains(it.x, it.y)) {
                    if (!state.open) ev.add(AtticEvent.Hot("door", state.machine, "nopower"))
                    return ev
                }
                state.misses++
                ev.add(AtticEvent.Miss(it.x, it.y))
                return ev
            }
            is AtticIntent.Place -> {
                if (state.machine || it.peg < 0 || it.peg >= state.placed.size) return ev
                if (it.r > 0) {
                    if (!gearsFound(d, state).contains(it.r)) return ev
                    for (i in state.placed.indices) if (state.placed[i] == it.r) state.placed[i] = 0
                }
                state.placed[it.peg] = it.r
                val res = Gears.evaluate(B, state.placed)
                ev.add(AtticEvent.Placed(it.peg, it.r, res))
                if (res.solved) { state.machine = true; ev.add(AtticEvent.Machine) }
                return ev
            }
            is AtticIntent.Word -> {
                if (!state.machine) { ev.add(AtticEvent.NoPower); return ev }
                if (state.open) return ev
                val r = Lock.submit(state.lock, d.riddles, it.word)
                ev.add(AtticEvent.Word(r.r, r.i))
                if (r.r == "solved" && Lock.done(state.lock)) { state.open = true; state.t1 = it.now; ev.add(AtticEvent.Open) }
                return ev
            }
            is AtticIntent.Hint -> {
                val left = state.hintAt + HINT_COOLDOWN - it.now
                if (left > 0) { ev.add(AtticEvent.Cool(left)); return ev }
                var h: AtticEvent? = null
                if (it.scope == "gears" && !state.machine) {
                    val have = gearsFound(d, state)
                    var i = 0
                    while (i < B.solution.size && h == null) {
                        if (state.placed[i] != B.solution[i] && have.contains(B.solution[i])) h = AtticEvent.HintGear(i, B.solution[i])
                        i++
                    }
                } else if (it.scope == "lock" && state.machine && !state.open) {
                    val i = if (it.i >= 0 && !state.lock.solved[it.i]) it.i else Lock.nextOpen(state.lock, 0)
                    val n = if (i < 0) -1 else Lock.reveal(state.lock, d.riddles, i)
                    if (n >= 0) h = AtticEvent.HintLetter(i, n)
                }
                if (h == null) {
                    val un = unfound(d, state)
                    if (un.isNotEmpty()) {
                        val m = un[Rng(state.seed + state.hints * 7919).int(un.size)]
                        h = AtticEvent.HintItem(m.id, m.x, m.y)
                    } else if (!state.machine) h = AtticEvent.HintMachine
                    else if (!state.open) h = AtticEvent.HintDoor
                }
                if (h != null) { state.hintAt = it.now; state.hints++; ev.add(h) } else ev.add(AtticEvent.NoHint)
                return ev
            }
        }
    }

    // ---------- saving ----------
    fun toJson(state: AtticState): String = Json.write(
        linkedMapOf<String, Any?>(
            "v" to VERSION, "seed" to state.seed, "found" to state.found, "placed" to state.placed.toList(), "machine" to state.machine,
            "lock" to linkedMapOf<String, Any?>("solved" to state.lock.solved.toList(), "reveal" to state.lock.reveal.toList()),
            "open" to state.open, "hintAt" to state.hintAt, "hints" to state.hints, "misses" to state.misses, "t0" to state.t0, "t1" to state.t1
        )
    )

    /** `value || 0` for a saved number. */
    private fun jsNum(j: J): Double = (j.raw as? Number)?.toDouble()?.takeIf { it != 0.0 && !it.isNaN() } ?: 0.0

    /** Validates saved data; returns a usable state or null. */
    fun restore(d: AtticData, text: String?): AtticState? {
        if (text == null) return null
        try {
            val o = J(Json.parse(text))
            if (o["v"].int(-1) != VERSION || o["found"].raw !is List<*> || o["placed"].raw !is List<*>) return null
            val ids = d.items.map { it.id }
            val s = create(d, o["seed"].int(0), jsNum(o["t0"]).toLong())
            val saved = o["found"].list.map { it.raw }
            saved.forEachIndexed { k, id -> if (id is String && ids.contains(id) && saved.indexOf(id) == k) s.found.add(id) }
            val sp = o["placed"].list
            for (i in s.placed.indices) {
                val v = if (i < sp.size) sp[i].raw else null
                if (v is Number && d.board.radii.any { it.toDouble() == v.toDouble() }) s.placed[i] = v.toInt()
            }
            s.machine = o["machine"].truthy
            val lk = o["lock"]
            if (lk.raw is Map<*, *> && lk["solved"].raw is List<*> && lk["solved"].list.size == s.lock.solved.size) {
                s.lock.solved = BooleanArray(s.lock.solved.size) { lk["solved"][it].truthy }
                val rv = lk["reveal"]
                s.lock.reveal = IntArray(s.lock.solved.size) { if (rv.raw is List<*> && it < rv.list.size) rv[it].int(0) else 0 }
            }
            s.open = o["open"].truthy && Lock.done(s.lock)
            s.hints = o["hints"].int(0)
            s.misses = o["misses"].int(0)
            s.t1 = jsNum(o["t1"]).toLong()
            return s
        } catch (e: Exception) {
            return null
        }
    }
}
