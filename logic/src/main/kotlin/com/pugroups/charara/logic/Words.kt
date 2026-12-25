package com.pugroups.charara.logic

import java.util.TreeMap

class WordsState(n: Int) {
    val found = BooleanArray(n)
    val hinted = HashSet<Int>()
    val bonus = ArrayList<String>()
    var hints = 0
    var wrong = 0
    /** The wrong words so far: the same one again is not a new mistake. */
    val wrongWords = HashSet<String>()
}

class Cell(val r: Int, val c: Int, val ch: String)

/** r: "word" (a crossword word; i = its index, auto = other words its letters completed), "bonus", "again", "short", "known" (a real word that is not asked for) or "no". */
class WordsResult(val r: String, val i: Int, val auto: List<Int>)

class WordsHint(val r: Int, val c: Int, val ch: String, val auto: List<Int>)

/**
 * The word wheel with a small crossword. The player forms words from the ring's letters; a word of the crossword is written
 * into the grid, any other word the ring can spell and the list accepts is a bonus word. d "h" runs along +c, d "v" along +r;
 * the view mirrors columns for right-to-left text, this module never does.
 */
object Words {
    const val MIN_LEN = 3
    /** The wrong word that loses the level. */
    const val WRONG_MAX = 5

    fun lost(state: WordsState): Boolean = state.wrong >= WRONG_MAX
    fun key(r: Int, c: Int) = r * 32 + c

    fun create(level: WordsLevel) = WordsState(level.words.size)

    /** The grid cells of word i, first letter first. */
    fun cells(level: WordsLevel, i: Int): List<Cell> {
        val x = level.words[i]
        return Text.chars(x.w).mapIndexed { k, ch -> Cell(x.r + (if (x.d == 'v') k else 0), x.c + (if (x.d == 'h') k else 0), ch) }
    }

    /** Letters visible right now: key -> letter. A cell is visible when a found word or a hint wrote it. */
    fun shown(state: WordsState, level: WordsLevel): Map<Int, String> {
        val out = HashMap<Int, String>()
        level.words.indices.forEach { i ->
            for (p in cells(level, i)) {
                val k = key(p.r, p.c)
                if (state.found[i] || state.hinted.contains(k)) out[k] = p.ch
            }
        }
        return out
    }

    /** A word whose cells are all visible counts as found (its letters came from crossing words or hints). Returns the words newly found. */
    fun sweep(state: WordsState, level: WordsLevel): List<Int> {
        val auto = ArrayList<Int>()
        var again = true
        while (again) {
            again = false
            val sh = shown(state, level)
            level.words.indices.forEach { i ->
                if (!state.found[i] && cells(level, i).all { sh[key(it.r, it.c)] != null }) {
                    state.found[i] = true
                    auto.add(i)
                    again = true
                }
            }
        }
        return auto
    }

    /** A word was formed on the wheel. */
    fun submit(state: WordsState, level: WordsLevel, word: String): WordsResult {
        val w = Text.norm(word)
        if (w.length < MIN_LEN) return WordsResult("short", -1, emptyList())
        for (i in level.words.indices) {
            if (Text.norm(level.words[i].w) != w) continue
            if (state.found[i]) return WordsResult("again", i, emptyList())
            state.found[i] = true
            return WordsResult("word", i, sweep(state, level))
        }
        for (a in level.accept) {
            if (Text.norm(a) != w) continue
            if (state.bonus.contains(w)) return WordsResult("again", -1, emptyList())
            state.bonus.add(w)
            return WordsResult("bonus", -1, emptyList())
        }
        if (w in level.known) return WordsResult("known", -1, emptyList())
        if (state.wrongWords.add(w)) state.wrong++
        return WordsResult("no", -1, emptyList())
    }

    /** Writes one hidden letter into the grid: the cell crossed by the most unfound words, ties by word order then position. */
    fun hint(state: WordsState, level: WordsLevel): WordsHint? {
        val sh = shown(state, level)
        val cover = HashMap<Int, Int>()
        level.words.indices.forEach { i ->
            if (state.found[i]) return@forEach
            for (p in cells(level, i)) { val k = key(p.r, p.c); cover[k] = (cover[k] ?: 0) + 1 }
        }
        var best: Cell? = null
        var bestKey = 0
        var bestScore = 0.0
        level.words.indices.forEach { i ->
            if (state.found[i]) return@forEach
            cells(level, i).forEachIndexed { pos, p ->
                val k = key(p.r, p.c)
                if (sh[k] != null) return@forEachIndexed
                val score = cover[k]!! * 100 - i * 4 - pos * 0.01
                if (best == null || score > bestScore) { best = p; bestKey = k; bestScore = score }
            }
        }
        val b = best ?: return null
        state.hinted.add(bestKey)
        state.hints++
        return WordsHint(b.r, b.c, b.ch, sweep(state, level))
    }

    fun done(state: WordsState) = state.found.all { it }
    fun left(state: WordsState) = state.found.count { !it }

    /** 0 until finished; 1 star for finishing, 2 with at most one hint, 3 with at most one hint and two bonus words (or all of them if fewer). */
    fun stars(state: WordsState, level: WordsLevel): Int {
        if (!done(state)) return 0
        if (state.hints > 1) return 1
        return if (state.bonus.size >= minOf(2, level.accept.size)) 3 else 2
    }

    /** Data check used by the tests. Returns the problems; empty when the level is sound. */
    fun validate(level: WordsLevel): List<String> {
        val errs = ArrayList<String>()
        val W = level.w
        val H = level.h
        val cnt = HashMap<String, Int>()
        val grid = HashMap<Int, String>()
        level.letters.forEach { cnt[it] = (cnt[it] ?: 0) + 1 }
        fun spell(w: String): Boolean {
            val m = HashMap<String, Int>()
            return Text.chars(w).all { ch -> m[ch] = (m[ch] ?: 0) + 1; m[ch]!! <= (cnt[ch] ?: 0) }
        }
        if (level.letters.size < 4 || level.letters.size > 7) errs.add("ring size " + level.letters.size)
        val seen = HashSet<String>()
        level.words.forEachIndexed { i, x ->
            val tag = "word $i ${x.w}: "
            if (Text.chars(x.w).size < MIN_LEN) errs.add(tag + "too short")
            if (Text.norm(x.w) != x.w) errs.add(tag + "not normalised")
            if (!spell(x.w)) errs.add(tag + "not spellable from the ring")
            if (seen.contains(x.w)) errs.add(tag + "duplicate")
            seen.add(x.w)
            if (x.d != 'h' && x.d != 'v') errs.add(tag + "bad direction")
            for (p in cells(level, i)) {
                if (p.r < 0 || p.c < 0 || p.r >= H || p.c >= W) { errs.add(tag + "outside the grid"); continue }
                val k = key(p.r, p.c)
                val g = grid[k]
                if (g != null && g != p.ch) errs.add(tag + "clashes at ${p.r},${p.c}")
                grid[k] = p.ch
            }
        }
        // every run of two or more letters in a line must be exactly one placed word
        class LineRun(val a: Int, val start: Int, val len: Int)
        fun runs(dir: Char): List<LineRun> {
            val out = ArrayList<LineRun>()
            for (a in 0 until (if (dir == 'h') H else W)) {
                var start = -1
                for (b in 0..(if (dir == 'h') W else H)) {
                    val r = if (dir == 'h') a else b
                    val c = if (dir == 'h') b else a
                    val has = r < H && c < W && grid[key(r, c)] != null
                    if (has && start < 0) start = b
                    if (!has && start >= 0) {
                        if (b - start >= 2) out.add(LineRun(a, start, b - start))
                        start = -1
                    }
                }
            }
            return out
        }
        for (dir in charArrayOf('h', 'v')) {
            val placed = level.words.filter { it.d == dir }
            val rs = runs(dir)
            for (run in rs) {
                val ok = placed.any { x ->
                    val a = if (dir == 'h') x.r else x.c
                    val s = if (dir == 'h') x.c else x.r
                    a == run.a && s == run.start && Text.chars(x.w).size == run.len
                }
                if (!ok) errs.add("unplanned $dir run at line ${run.a} from ${run.start} length ${run.len}")
            }
            for (x in placed) {
                val a = if (dir == 'h') x.r else x.c
                val s = if (dir == 'h') x.c else x.r
                if (rs.none { run -> a == run.a && s == run.start && Text.chars(x.w).size == run.len }) errs.add("word ${x.w} is not a whole run")
            }
        }
        // one connected picture
        if (level.words.isNotEmpty()) {
            val keys = level.words.indices.map { i -> cells(level, i).map { key(it.r, it.c) } }
            val reach = TreeMap<Int, Boolean>()
            reach[0] = true
            val queue = arrayListOf(0)
            while (queue.isNotEmpty()) {
                val i = queue.removeAt(queue.size - 1)
                for (j in level.words.indices) {
                    if (i != j && !reach.containsKey(j) && keys[j].any { keys[i].contains(it) }) { reach[j] = true; queue.add(j) }
                }
            }
            if (reach.size != level.words.size) errs.add("the crossword is not connected")
        }
        // every ring letter is used by a placed word
        for (ch in level.letters) if (level.words.none { it.w.contains(ch) }) errs.add("ring letter $ch is unused")
        // bonus words
        val bs = HashSet<String>()
        for (b in level.accept) {
            val tag = "bonus $b: "
            if (Text.norm(b) != b) errs.add(tag + "not normalised")
            if (Text.chars(b).size < MIN_LEN) errs.add(tag + "too short")
            if (!spell(b)) errs.add(tag + "not spellable from the ring")
            if (seen.contains(b)) errs.add(tag + "is also a crossword word")
            if (bs.contains(b)) errs.add(tag + "duplicate")
            bs.add(b)
        }
        return errs
    }
}
