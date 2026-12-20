package com.pugroups.charara.logic

/** The kinds of round of the friends challenge. */
enum class RoundKind(val key: String, val label: String) {
    QUIZ("quiz", "سؤال"),
    RIDDLE("riddle", "لغز"),
    SCRAMBLE("scramble", "رتّب الحروف"),
    RACE("race", "سباق مراحل");

    companion object {
        fun of(key: String): RoundKind? = values().firstOrNull { it.key == key }
    }
}

/** The power cards: a player holds at most two and plays one before answering. */
enum class PartyCard(val key: String, val label: String, val hint: String) {
    SHIELD("shield", "الدرع", "يحمي سلسلتك من الخطأ التالي"),
    DOUBLE("double", "الرهان", "نقاط هذه الجولة مضاعفة إن أصبت، وتخسر 50 نقطة إن أخطأت"),
    FIFTY("fifty", "حذف خيارين", "يخفي خيارين، أو يكشف حرفًا"),
    STEAL("steal", "أخذ نقاط من صديق", "إن أصبت تأخذ 40 نقطة من المتصدّر");

    companion object {
        fun of(key: String): PartyCard? = values().firstOrNull { it.key == key }
    }
}

/**
 * The rules a room's owner chooses: how many play, the ceiling of the points (the first to pass it wins), how long a question lasts,
 * which kinds of round and which categories are used, and whether the heat and the power cards are on.
 */
class PartyRules {
    /** Players in the room, the owner included (2 to 8). */
    var maxPlayers = 6
    /** The points ceiling: the game ends after the round in which somebody reaches it. 0 = no ceiling (the rounds decide). */
    var target = 1000
    /** The most rounds to play. 0 = until the ceiling is reached. */
    var rounds = 12
    /** Seconds for a question. */
    var timeSec = 15
    /** Seconds for a race on a level. */
    var raceSec = 120
    var kinds: MutableSet<RoundKind> = linkedSetOf(RoundKind.QUIZ, RoundKind.RIDDLE, RoundKind.SCRAMBLE, RoundKind.RACE)
    /** Ids of the question categories in use; empty = all of them. */
    var cats: MutableSet<String> = linkedSetOf()
    /** 0 = all levels, 1 easy, 2 medium, 3 hard. */
    var level = 0
    /** «سخونة الإجابة»: a streak of right answers multiplies the points. */
    var heat = true
    var powers = true
    /** The kinds of level a race may use. */
    var raceTypes: MutableSet<LevelType> = linkedSetOf(
        LevelType.WATER, LevelType.NUTS, LevelType.RECTS, LevelType.ARROWS, LevelType.PICS, LevelType.PROVERB, LevelType.WORDS
    )

    /** Brings every value into its allowed range. */
    fun normalize(): PartyRules {
        maxPlayers = maxPlayers.coerceIn(2, MAX_PLAYERS)
        target = if (target <= 0) 0 else target.coerceIn(100, 10000)
        rounds = if (rounds <= 0) 0 else rounds.coerceIn(2, 60)
        if (target == 0 && rounds == 0) rounds = 12
        timeSec = timeSec.coerceIn(6, 60)
        raceSec = raceSec.coerceIn(40, 400)
        if (kinds.isEmpty()) kinds.add(RoundKind.QUIZ)
        if (raceTypes.isEmpty()) raceTypes.addAll(listOf(LevelType.WATER, LevelType.RECTS, LevelType.ARROWS))
        level = level.coerceIn(0, 3)
        return this
    }

    fun copy(): PartyRules {
        val r = PartyRules()
        r.maxPlayers = maxPlayers; r.target = target; r.rounds = rounds; r.timeSec = timeSec; r.raceSec = raceSec
        r.kinds = LinkedHashSet(kinds); r.cats = LinkedHashSet(cats); r.level = level; r.heat = heat; r.powers = powers
        r.raceTypes = LinkedHashSet(raceTypes)
        return r
    }

    fun toMap(): Map<String, Any?> = mapOf(
        "mp" to maxPlayers, "tg" to target, "rn" to rounds, "ts" to timeSec, "rs" to raceSec,
        "k" to kinds.map { it.key }, "c" to cats.toList(), "lv" to level,
        "h" to (if (heat) 1 else 0), "p" to (if (powers) 1 else 0), "rt" to raceTypes.map { it.key }
    )

    companion object {
        const val MAX_PLAYERS = 8

        /** The kinds of level an owner may allow for the races. */
        val RACE_CHOICES = listOf(
            LevelType.WATER, LevelType.NUTS, LevelType.RECTS, LevelType.ARROWS,
            LevelType.BLOCKS, LevelType.PICS, LevelType.PROVERB, LevelType.WORDS
        )

        /** The choices the setup screen offers. */
        val TARGETS = listOf(500, 1000, 1500, 2500, 0)
        val ROUNDS = listOf(8, 12, 16, 24, 0)
        val TIMES = listOf(10, 15, 20, 30)
        val RACE_TIMES = listOf(90, 120, 180, 240)

        fun fromJ(j: J): PartyRules {
            val r = PartyRules()
            r.maxPlayers = j["mp"].int(6)
            r.target = j["tg"].int(1000)
            r.rounds = j["rn"].int(12)
            r.timeSec = j["ts"].int(15)
            r.raceSec = j["rs"].int(120)
            r.kinds = j["k"].list.mapNotNull { RoundKind.of(it.str("")) }.toCollection(LinkedHashSet())
            r.cats = j["c"].list.map { it.str("") }.filter { it.isNotEmpty() }.toCollection(LinkedHashSet())
            r.level = j["lv"].int(0)
            r.heat = j["h"].int(1) != 0
            r.powers = j["p"].int(1) != 0
            r.raceTypes = j["rt"].list.mapNotNull { k -> LevelType.values().firstOrNull { it.key == k.str("") } }.toCollection(LinkedHashSet())
            return r.normalize()
        }
    }
}

/** The points of a round and the heat. */
object PartyScoring {
    /** For a right answer, plus up to [SPEED] more for answering fast. */
    const val BASE = 100
    const val SPEED = 100
    /** The first right answer of a round gets this extra. */
    const val FIRST = 25
    /** What a lost bet costs. */
    const val BET_LOSS = 50
    /** What the steal card takes from the leader. */
    const val STEAL = 40
    /** The points of a race by place (1st .. 8th). */
    val RACE = intArrayOf(200, 150, 110, 80, 60, 40, 30, 20)
    /** The streaks at which a player is given a card. */
    const val CARD_EVERY = 3
    const val MAX_CARDS = 2

    val HEAT_NAMES = listOf("بارد", "دافئ", "ساخن", "مشتعل", "جمر")

    /** 0..SPEED: the faster the answer (milliseconds `ms` of `totalMs`), the more. */
    fun speedBonus(totalMs: Int, ms: Int): Int = if (totalMs <= 0) 0 else SPEED * (totalMs - ms.coerceIn(0, totalMs)) / totalMs

    /** The multiplier, in percent, of a right answer that makes the streak `streak`. */
    fun heatPercent(streak: Int): Int = if (streak <= 1) 100 else 100 + 25 * (minOf(streak, 5) - 1)

    /** 0 (cold) .. 4 (embers). */
    fun heatLevel(streak: Int): Int = when {
        streak >= 5 -> 4
        streak == 4 -> 3
        streak == 3 -> 2
        streak == 2 -> 1
        else -> 0
    }

    fun scale(points: Int, percent: Int): Int = (points * percent + 50) / 100

    fun racePoints(place: Int): Int = RACE[place.coerceIn(0, RACE.size - 1)]
}
