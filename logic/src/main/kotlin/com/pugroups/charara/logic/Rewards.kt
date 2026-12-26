package com.pugroups.charara.logic

/**
 * Coins: the small money of the game. A won level pays them and every hint costs them; stars stay for the palace. A player who is
 * out of coins can always play a level again to earn some.
 */
object CoinRules {
    /** What a new player has (and what a save from before coins is given, once). */
    const val START = 50
    /** The price of one hint, in every kind of level. */
    const val HINT = 10
    const val MAX = 99_999
    /**
     * The price of one more place (a tube, a bolt, a waiting place, a peg, a hole) for this one try. Every level can be won without; it
     * helps a player who has made a mistake.
     */
    const val PLACE = 10

    /** What a won level pays for the stars it was won with: 1, 2 or 3. */
    fun reward(stars: Int): Int = stars.coerceIn(1, 3)

    /** What the powers of the gem game cost: reshuffle, blow up one colour, blow up the whole board. */
    val POWERS = intArrayOf(10, 20, 30)
}

/** Hearts: how many a player can hold and how slowly a lost one comes back. */
object HeartRules {
    const val MAX = 5
    /** One heart comes back after this long (milliseconds). */
    const val REGEN_MS = 20L * 60_000L
    /** What winning a heart challenge gives. */
    const val CHALLENGE_REWARD = 1
    /** The heart challenge can be played this many times; each play (won or lost) is given back after [CHALLENGE_REGEN_MS]. */
    const val CHALLENGES = 2
    const val CHALLENGE_REGEN_MS = 20L * 60_000L
}

/** One thing the daily reward gives: 'c' coins, 's' stars, 'h' hearts. */
class Gift(val kind: Char, val amount: Int)

/** The daily reward: a road of seven days that ends at a chest and starts again. A missed day goes back to its beginning. */
object DailyRules {
    const val PUZZLE_COINS = 30
    val WEEK: List<List<Gift>> = listOf(
        listOf(Gift('c', 1)), listOf(Gift('c', 2)), listOf(Gift('s', 1)), listOf(Gift('c', 3)), listOf(Gift('h', 1)), listOf(Gift('s', 2)),
        listOf(Gift('c', 3), Gift('s', 3), Gift('h', HeartRules.MAX))
    )
    /** The place of a streak on the road, 0..6. */
    fun step(streak: Int): Int = (streak - 1).coerceAtLeast(0) % WEEK.size
}

/**
 * One slice of the lucky wheel. `kind`: 'n' nothing, 's' stars, 'h' hearts, 'c' coins. `weight` is the chance in 1/1000;
 * the weights of all prizes add up to 1000.
 */
class Prize(val kind: Char, val amount: Int, val weight: Int, val label: String)

/**
 * The lucky wheel: three spins in every half hour. The first spin of a window starts the clock; when thirty minutes have gone by,
 * the three spins are back. Prizes are mostly one star or nothing; a heart, three stars or more are rare.
 */
object WheelRules {
    const val SPINS = 3
    const val WINDOW_MS = 30L * 60_000L

    val prizes: List<Prize> = listOf(
        Prize('n', 0, 300, "حظ أوفر"),
        Prize('s', 1, 300, "نجمة"),
        Prize('s', 2, 90, "نجمتان"),
        Prize('s', 3, 30, "3 نجوم"),
        Prize('s', 5, 10, "5 نجوم"),
        Prize('h', 1, 80, "قلب"),
        Prize('h', 2, 15, "قلبان"),
        Prize('h', 5, 5, "كل القلوب"),
        Prize('c', 1, 80, "عملة"),
        Prize('c', 2, 60, "عملتان"),
        Prize('c', 3, 30, "3 عملات")
    )

    /** The slices of the wheel in drawing order: the index of the prize each one shows. Every prize has at least one slice. */
    val slices: List<Int> = listOf(1, 0, 5, 8, 2, 0, 9, 1, 4, 6, 10, 3, 7)

    /** Draws a prize by weight and returns its index in [prizes]. */
    fun pick(rng: Rng): Int {
        var r = (rng.next() * 1000.0).toInt().coerceIn(0, 999)
        for ((i, p) in prizes.withIndex()) {
            if (r < p.weight) return i
            r -= p.weight
        }
        return 1
    }

    /** A slice that shows prize `prize`, chosen at random when there are several. */
    fun sliceFor(prize: Int, rng: Rng): Int {
        val ids = slices.indices.filter { slices[it] == prize }
        return ids[rng.int(ids.size)]
    }
}

/**
 * The rare star in the sky: touching a small cloud or a boat sometimes drops one. There is a pause between two drops and a limit
 * for each day, so tapping the sky all day is not a way to get rich.
 */
object SkyRules {
    const val CHANCE_PER_MILLE = 70
    const val COOLDOWN_MS = 3L * 60_000L
    const val DAILY_MAX = 8
    const val DAY_MS = 86_400_000L
}

/** What spinning the wheel gave: the prize (index into [WheelRules.prizes]) and the slice the wheel should stop on. */
class SpinResult(val prize: Int, val slice: Int) {
    val info: Prize get() = WheelRules.prizes[prize]
}
