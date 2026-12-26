package com.pugroups.charara.logic

/** One multiple-choice question of a contest level: `opts[0]` is the right answer; the game shows the options in a fixed shuffled order. */
class TriviaQ(val q: String, val opts: List<String>, val note: String)

/** A contest level: a few questions on one subject (`topic`), each answered by touching one of four options. */
class TriviaLevel(val name: String, val topic: String, val qs: List<TriviaQ>)

class TriviaState(val n: Int, val seed: Int) {
    var at = 0
    var wrong = 0
    var hints = 0
    /** Has the current question been answered right? (Then the note shows and the next one waits for a touch.) */
    var solved = false
    /** order[k] is the index in `opts` of the option shown at place k of the current question. */
    var order: IntArray = IntArray(4) { it }
    /** The places (not the indexes) crossed out so far on the current question: by a wrong touch or by a hint. */
    val out = BooleanArray(4)
    /** The questions answered right so far. */
    var right = 0

    fun mistakes() = wrong + hints
}

/** r: "right", "wrong" or "again" (the place was crossed out already or the question is over). */
class TriviaPick(val r: String, val place: Int)

/**
 * Contest levels: the player answers the questions one after the other, a wrong touch crosses the option out and the player
 * tries again, so every question ends with the right answer and the short note that explains it. Mistakes and hints cost stars:
 * three stars up to one of them, two up to half the number of questions, then one. The second wrong answer of a contest loses it (hints do not count for that).
 */
object Trivia {
    const val OPTIONS = 4
    /** The wrong answer, counted over the whole contest, that loses it. */
    const val WRONG_MAX = 2

    fun lost(s: TriviaState): Boolean = s.wrong >= WRONG_MAX

    fun create(level: TriviaLevel, seed: Int): TriviaState {
        val s = TriviaState(level.qs.size, seed)
        enter(s, 0)
        return s
    }

    /** The order the options of question `i` are shown in: the same every time for the same level, seed and question. */
    fun orderOf(seed: Int, i: Int): IntArray {
        val a = (0 until OPTIONS).toMutableList()
        Rng(seed * 7919 + i * 104729 + 13).shuffle(a)
        return a.toIntArray()
    }

    private fun enter(s: TriviaState, i: Int) {
        s.at = i
        s.solved = false
        s.order = orderOf(s.seed, i)
        s.out.fill(false)
    }

    /** What to go on from later, and going on from it. */
    fun keep(s: TriviaState): Kept = if (s.at == 0 && !s.solved && s.mistakes() == 0) emptyMap()
        else mapOf("at" to s.at, "w" to s.wrong, "h" to s.hints, "ok" to s.solved, "x" to Keep.bits(s.out), "r" to s.right)

    fun resume(s: TriviaState, j: J) {
        val i = j["at"].int
        require(i in 0 until s.n)
        enter(s, i)
        Keep.bits(j["x"], s.out)
        s.wrong = j["w"].int; s.hints = j["h"].int; s.solved = j["ok"].truthy; s.right = j["r"].int
    }

    /** The place at which the right answer of the current question is shown. */
    fun rightPlace(s: TriviaState): Int = s.order.indexOf(0)

    /** The player touches the option shown at `place`. */
    fun pick(s: TriviaState, place: Int): TriviaPick {
        if (s.solved || place !in 0 until OPTIONS || s.out[place]) return TriviaPick("again", place)
        if (s.order[place] == 0) {
            s.solved = true
            s.right++
            return TriviaPick("right", place)
        }
        s.out[place] = true
        s.wrong++
        return TriviaPick("wrong", place)
    }

    /** Crosses two wrong options out (one when only two are left standing); returns how many were crossed, 0 when there is nothing to take away. */
    fun hint(s: TriviaState): Int {
        if (s.solved) return 0
        val left = (0 until OPTIONS).filter { !s.out[it] && s.order[it] != 0 }
        if (left.size <= 1) return 0
        // the first two wrong options in a fixed pseudo-random order, so that a hint is the same for everyone
        val pick = left.toMutableList()
        Rng(s.seed * 31 + s.at * 7 + s.hints).shuffle(pick)
        val k = minOf(2, left.size - 1)
        for (j in 0 until k) s.out[pick[j]] = true
        s.hints++
        return k
    }

    /** Moves to the next question; false when the level is over. */
    fun next(s: TriviaState): Boolean {
        if (s.at + 1 >= s.n) return false
        enter(s, s.at + 1)
        return true
    }

    fun done(s: TriviaState) = s.at + 1 >= s.n && s.solved

    /** Stars still within reach: 3 up to one mistake or hint, 2 up to half the questions (at least two), then 1. */
    fun potential(s: TriviaState): Int {
        val m = s.mistakes()
        return if (m <= 1) 3 else if (m <= maxOf(2, s.n / 2)) 2 else 1
    }

    fun stars(s: TriviaState) = if (done(s)) potential(s) else 0

    /** Data check for tests. */
    fun validate(level: TriviaLevel): List<String> {
        val errs = ArrayList<String>()
        if (level.name.isBlank() || level.topic.isBlank()) errs.add("no name or topic")
        if (level.qs.size !in 5..8) errs.add("${level.qs.size} questions (5 to 8 wanted)")
        val seen = HashSet<String>()
        level.qs.forEachIndexed { i, q ->
            val tag = "question ${i + 1} (${q.q.take(24)}): "
            if (q.opts.size != OPTIONS) errs.add(tag + "${q.opts.size} options")
            val norm = q.opts.map { Text.norm(it) }
            if (norm.toSet().size != norm.size) errs.add(tag + "repeated options")
            if (q.opts.any { it.isBlank() || it.length > 60 }) errs.add(tag + "an option is empty or too long")
            if (q.q.isBlank() || q.q.length > 150) errs.add(tag + "the question is empty or too long")
            if (q.note.isBlank() || q.note.length > 220) errs.add(tag + "the note is empty or too long")
            if (q.opts.isNotEmpty() && q.opts[0].length >= 5 && Text.norm(q.q).contains(Text.norm(q.opts[0]))) errs.add(tag + "the question gives the answer away")
            if (!seen.add(q.q)) errs.add(tag + "repeated question")
        }
        return errs
    }
}
