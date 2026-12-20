package com.pugroups.charara.logic

/** A race: every player plays the same level of the campaign, and the quickest to finish wins the most. */
class RaceSpec(val type: LevelType, val ref: Int, val name: String)

/**
 * One round of the friends challenge as the room's owner holds it (with the answer). [publicMap] is what the players are sent
 * when the round opens: never the answer.
 */
class RoundSpec(
    val kind: RoundKind, val title: String, val cat: String, val text: String,
    /** Choices (quiz, riddle) or the shuffled letters (scramble). */
    val opts: List<String>,
    /** Index of the right choice (quiz, riddle). */
    val answer: Int,
    /** The right word, normalised (scramble). */
    val word: String,
    val note: String, val sec: Int, val race: RaceSpec?, val sudden: Boolean
) {
    val letters: Int get() = Text.chars(word).size

    fun introMap(no: Int, total: Int, sdIds: List<Int>): Map<String, Any?> = mapOf(
        "t" to "intro", "r" to no, "of" to total, "kind" to kind.key, "title" to title, "cat" to cat, "sec" to sec,
        "sd" to sdIds, "race" to race?.let { mapOf("type" to it.type.key, "name" to it.name) }
    )

    fun publicMap(no: Int): Map<String, Any?> = mapOf(
        "t" to "round", "r" to no, "kind" to kind.key, "title" to title, "cat" to cat, "q" to text, "o" to opts,
        "sec" to sec, "len" to (if (kind == RoundKind.SCRAMBLE) letters else 0), "sd" to (if (sudden) 1 else 0),
        "race" to race?.let { mapOf("type" to it.type.key, "ref" to it.ref, "name" to it.name) }
    )
}

/** How many boards of each kind of level a race may choose from (so that the same boards exist on every phone). */
class RaceCatalog(val counts: Map<LevelType, Int>) {
    fun count(t: LevelType): Int = counts[t] ?: 0

    companion object {
        fun of(d: GameData) = RaceCatalog(
            mapOf(
                LevelType.WATER to d.puzzles.water.size, LevelType.NUTS to d.puzzles.nuts.size, LevelType.RECTS to d.puzzles.rects.size,
                LevelType.ARROWS to d.puzzles.arrows.size, LevelType.BLOCKS to d.puzzles.blocks.size, LevelType.PICS to d.puzzles.pics.size,
                LevelType.PROVERB to d.puzzles.proverbs.size, LevelType.WORDS to d.words.size, LevelType.HIDDEN to d.hidden.size,
                LevelType.MATCH3 to d.match.size
            )
        )
    }
}

/** What two phones must agree on to play together: the protocol and the content (the same boards exist, the same bank). */
object PartyStamp {
    fun of(bank: PartyBank, catalog: RaceCatalog): String =
        "p" + PartyProto.VERSION + "-" + bank.ver + "-" + bank.questions.size + "-" +
            catalog.counts.entries.sortedBy { it.key.key }.joinToString("") { it.key.key.take(2) + it.value }
}

/** Chooses the rounds of a game from the rules and the content, from a seed (the same seed makes the same game). */
class PartyMaker(
    private val bank: PartyBank, private val riddles: List<Riddle>, private val rules: PartyRules,
    private val catalog: RaceCatalog, seed: Int
) {
    private val rng = Rng(seed)
    private val usedQ = HashSet<Int>()
    private val usedR = HashSet<Int>()
    private val history = ArrayList<RoundKind>()

    private fun raceTypes(): List<LevelType> = rules.raceTypes.filter { catalog.count(it) > 0 }

    private fun available(sudden: Boolean): List<RoundKind> {
        val out = ArrayList<RoundKind>()
        for (k in rules.kinds) {
            if (k == RoundKind.RACE && (sudden || raceTypes().isEmpty())) continue
            if ((k == RoundKind.RIDDLE || k == RoundKind.SCRAMBLE) && riddles.size < 4) continue
            if (k == RoundKind.QUIZ && bank.questions.isEmpty()) continue
            out.add(k)
        }
        return if (out.isEmpty()) listOf(if (bank.questions.isNotEmpty()) RoundKind.QUIZ else RoundKind.RIDDLE) else out
    }

    private fun weight(k: RoundKind) = when (k) {
        RoundKind.QUIZ -> 5
        RoundKind.RIDDLE -> 2
        RoundKind.SCRAMBLE -> 2
        RoundKind.RACE -> 2
    }

    private fun chooseKind(sudden: Boolean): RoundKind {
        var pool = available(sudden)
        if (sudden) return if (RoundKind.QUIZ in pool) RoundKind.QUIZ else pool[0]
        // never three of a kind in a row, never two races in a row, never a race first
        val n = history.size
        val filtered = pool.filter { k ->
            !(n >= 2 && history[n - 1] == k && history[n - 2] == k) &&
                !(k == RoundKind.RACE && (n == 0 || history[n - 1] == RoundKind.RACE))
        }
        if (filtered.isNotEmpty()) pool = filtered
        val total = pool.sumOf { weight(it) }
        var r = rng.int(total)
        for (k in pool) {
            r -= weight(k)
            if (r < 0) return k
        }
        return pool[0]
    }

    fun next(sudden: Boolean = false): RoundSpec {
        val kind = chooseKind(sudden)
        history.add(kind)
        return when (kind) {
            RoundKind.QUIZ -> quiz(sudden)
            RoundKind.RIDDLE -> riddle(sudden)
            RoundKind.SCRAMBLE -> scramble(sudden)
            RoundKind.RACE -> race()
        }
    }

    private fun pickFresh(pool: List<Int>, used: MutableSet<Int>): Int {
        var fresh = pool.filter { it !in used }
        if (fresh.isEmpty()) {
            used.removeAll(pool.toSet())
            fresh = pool
        }
        val p = fresh[rng.int(fresh.size)]
        used.add(p)
        return p
    }

    private fun quiz(sudden: Boolean): RoundSpec {
        val qs = bank.questions
        var pool = qs.indices.filter { i -> (rules.cats.isEmpty() || qs[i].cat in rules.cats) && (rules.level == 0 || qs[i].d == rules.level) }
        if (pool.size < 4) pool = qs.indices.filter { i -> rules.cats.isEmpty() || qs[i].cat in rules.cats }
        if (pool.isEmpty()) pool = qs.indices.toList()
        val q = qs[pickFresh(pool, usedQ)]
        val order = arrayListOf(0, 1, 2, 3)
        rng.shuffle(order)
        return RoundSpec(
            RoundKind.QUIZ, if (sudden) "سؤال فاصل" else "سؤال", bank.catName(q.cat), q.q, order.map { q.opts[it] },
            order.indexOf(0), "", q.note, rules.timeSec, null, sudden
        )
    }

    private fun riddle(sudden: Boolean): RoundSpec {
        val i = pickFresh(riddles.indices.toList(), usedR)
        val r = riddles[i]
        val right = Text.norm(r.a)
        val others = riddles.map { it.a }.distinctBy { Text.norm(it) }.filter { Text.norm(it) != right }.toMutableList()
        rng.shuffle(others)
        // answers of a similar length make better decoys
        val decoys = others.sortedBy { Math.abs(Text.norm(it).length - right.length) }.take(3)
        val all = ArrayList<String>(decoys)
        all.add(r.a)
        rng.shuffle(all)
        return RoundSpec(
            RoundKind.RIDDLE, if (sudden) "لغز فاصل" else "لغز", "ألغاز", r.q, all, all.indexOf(r.a), "", r.note,
            rules.timeSec + 5, null, sudden
        )
    }

    private fun scramble(sudden: Boolean): RoundSpec {
        val ok = riddles.indices.filter { val n = Text.norm(riddles[it].a); n.length in 3..7 && !n.contains(' ') }
        val i = pickFresh(if (ok.isEmpty()) riddles.indices.toList() else ok, usedR)
        val r = riddles[i]
        val word = Text.norm(r.a)
        val letters = Text.chars(word)
        var tiles: MutableList<String> = ArrayList(letters)
        for (attempt in 0 until 12) {
            tiles = ArrayList(letters)
            rng.shuffle(tiles)
            if (tiles != letters || letters.toSet().size == 1) break
        }
        return RoundSpec(
            RoundKind.SCRAMBLE, if (sudden) "ترتيب فاصل" else "رتّب الحروف", "ألغاز", r.q, tiles, -1, word, r.note,
            rules.timeSec + 10, null, sudden
        )
    }

    private fun race(): RoundSpec {
        val t = raceTypes().let { it[rng.int(it.size)] }
        val n = catalog.count(t)
        // the middle of the boards: not the first, easy ones, and not the long, hard ones
        val lo = when (t) {
            LevelType.WORDS -> minOf(2, n - 1)
            else -> n / 5
        }
        val hi = when (t) {
            LevelType.BLOCKS -> maxOf(lo + 1, n / 3)
            LevelType.WORDS -> maxOf(lo + 1, n * 5 / 8)
            else -> maxOf(lo + 1, n * 3 / 5)
        }.coerceAtMost(n)
        val ref = (lo + rng.int(maxOf(1, hi - lo))).coerceIn(0, n - 1)
        val name = RACE_NAMES[t] ?: "سباق"
        return RoundSpec(RoundKind.RACE, "سباق", name, "", emptyList(), -1, "", "", rules.raceSec, RaceSpec(t, ref, name), false)
    }

    companion object {
        val RACE_NAMES: Map<LevelType, String> = mapOf(
            LevelType.WATER to "سباق الأنابيب", LevelType.NUTS to "سباق الصواميل", LevelType.RECTS to "سباق المستطيلات",
            LevelType.ARROWS to "سباق الأسهم", LevelType.BLOCKS to "سباق المكعبات", LevelType.PICS to "سباق الكلمات بالصور",
            LevelType.PROVERB to "سباق الحكمة", LevelType.WORDS to "سباق عجلة الكلمات", LevelType.HIDDEN to "سباق الأشياء الضائعة",
            LevelType.MATCH3 to "سباق الجواهر"
        )
    }
}
