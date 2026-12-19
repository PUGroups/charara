package com.pugroups.charara.logic

class QuizState(n: Int) {
    var at = 0
    val solved = BooleanArray(n)
    val reveal = IntArray(n)
    var wrong = 0
    var hints = 0
}

/** r: "right", "wrong", "short" or "again". */
class QuizSubmit(val r: String, val i: Int)

class QuizHint(val i: Int, val k: Int, val ch: String)

/**
 * Riddle levels: a few riddles answered one at a time on a letter wheel. The wheel of a riddle holds the answer's letters plus
 * a few decoys from a seeded Rng, so a riddle always shows the same wheel. Hints reveal letters, never the whole word.
 */
object Quiz {
    const val POOL = "ابتثجحخدذرزسشصضطظعغفقكلمنهوي"
    const val MAX_RING = 8

    fun create(level: QuizLevel) = QuizState(level.riddles.size)

    fun answer(level: QuizLevel, i: Int): String = Text.norm(level.riddles[i].a)

    /** The wheel of riddle i: the answer's letters plus decoys, in a fixed order. */
    fun ring(level: QuizLevel, i: Int): List<String> {
        val ans = Text.chars(answer(level, i))
        var seed = 7 + i * 131
        for (ch in ans) seed = seed * 31 + ch[0].code
        val rng = Rng(seed)
        val pool = Text.chars(POOL).filter { !ans.contains(it) }.toMutableList()
        rng.shuffle(pool)
        val decoys = maxOf(2, 6 - ans.size)
        val out = ArrayList<String>(ans)
        out.addAll(pool.take(maxOf(0, minOf(decoys, MAX_RING - ans.size))))
        rng.shuffle(out)
        return out
    }

    fun submit(state: QuizState, level: QuizLevel, word: String): QuizSubmit {
        val i = state.at
        val w = Text.norm(word)
        if (state.solved[i]) return QuizSubmit("again", i)
        if (w.length < 2) return QuizSubmit("short", i)
        if (w == answer(level, i)) { state.solved[i] = true; return QuizSubmit("right", i) }
        state.wrong++
        return QuizSubmit("wrong", i)
    }

    /** Shows one more letter of the current answer (never the whole word). */
    fun hint(state: QuizState, level: QuizLevel): QuizHint? {
        val i = state.at
        val ans = Text.chars(answer(level, i))
        if (state.solved[i] || state.reveal[i] >= ans.size - 1) return null
        val k = state.reveal[i]++
        state.hints++
        return QuizHint(i, k, ans[k])
    }

    /** Moves to the next unsolved riddle; returns its index, -1 when all are solved. */
    fun next(state: QuizState): Int {
        val n = state.solved.size
        for (k in 1..n) {
            val i = (state.at + k) % n
            if (!state.solved[i]) { state.at = i; return i }
        }
        return -1
    }

    fun done(state: QuizState) = state.solved.all { it }
    fun mistakes(state: QuizState) = state.wrong + state.hints

    /** Stars the player can still reach: 3 up to one mistake or hint, 2 up to four, then 1. */
    fun potential(state: QuizState): Int {
        val m = mistakes(state)
        return if (m <= 1) 3 else if (m <= 4) 2 else 1
    }

    fun stars(state: QuizState) = if (done(state)) potential(state) else 0

    /** Data check for tests. */
    fun validate(level: QuizLevel): List<String> {
        val errs = ArrayList<String>()
        val seen = HashSet<String>()
        if (level.riddles.size < 3) errs.add("fewer than three riddles")
        level.riddles.forEachIndexed { i, r ->
            val tag = "riddle $i ${r.a}: "
            val a = Text.norm(r.a)
            if (a != r.a) errs.add(tag + "answer not normalised")
            if (r.a.any { it.code in intArrayOf(0x0621, 0x0624, 0x0626, 0x0649, 0x0622, 0x0623, 0x0625) }) errs.add(tag + "answer has a hamza or alef maqsura")
            if (a.length < 3 || a.length > 6) errs.add(tag + "answer length " + a.length)
            if (Text.norm(r.q).contains(a)) errs.add(tag + "the clue contains the answer")
            if (r.q.isEmpty() || r.note.isEmpty()) errs.add(tag + "missing clue or note")
            if (seen.contains(a)) errs.add(tag + "duplicate answer")
            seen.add(a)
            val ring = ring(level, i)
            val m = HashMap<String, Int>()
            ring.forEach { m[it] = (m[it] ?: 0) + 1 }
            Text.chars(a).forEach { m[it] = (m[it] ?: 0) - 1 }
            if (m.values.any { it < 0 }) errs.add(tag + "the wheel cannot spell the answer")
            if (ring.size > MAX_RING || ring.size < 5) errs.add(tag + "wheel size " + ring.size)
        }
        return errs
    }
}

class LockState(n: Int) {
    var solved = BooleanArray(n)
    var reveal = IntArray(n)
}

/** r: "solved", "again", "wrong" or "short". */
class LockResult(val r: String, val i: Int)

/** The attic's riddle lock: a word typed on the wheel solves whichever riddle it answers, in any order. */
object Lock {
    fun create(riddles: List<Riddle>) = LockState(riddles.size)

    fun submit(lock: LockState, riddles: List<Riddle>, word: String): LockResult {
        val w = Text.norm(word)
        if (w.length < 3) return LockResult("short", -1)
        for (i in riddles.indices) {
            if (Text.norm(riddles[i].a) == w) {
                if (lock.solved[i]) return LockResult("again", i)
                lock.solved[i] = true
                return LockResult("solved", i)
            }
        }
        return LockResult("wrong", -1)
    }

    fun done(lock: LockState) = lock.solved.all { it }
    fun left(lock: LockState) = lock.solved.count { !it }

    /** Reveals one more letter of riddle i (never the whole word); returns the letters now shown, -1 if none. */
    fun reveal(lock: LockState, riddles: List<Riddle>, i: Int): Int {
        val len = Text.norm(riddles[i].a).length
        if (lock.solved[i] || lock.reveal[i] >= len - 1) return -1
        return ++lock.reveal[i]
    }

    /** First unsolved riddle at or after `from`, wrapping; -1 when all are solved. */
    fun nextOpen(lock: LockState, from: Int): Int {
        val n = lock.solved.size
        for (k in 0 until n) {
            val i = (from + k) % n
            if (!lock.solved[i]) return i
        }
        return -1
    }
}
