package com.pugroups.charara.logic

import kotlin.math.ceil

/** Best result of one level: stars 0..3 and how many times it was played. */
class Progress(var s: Int, var n: Int)

/** What recording a finished level did. */
class Recorded(val gain: Int, val first: Boolean)

/** What buying (or changing the look of) a place did. */
class BuyResult(val ok: Boolean, val free: Boolean = false, val reason: String? = null, val need: Int = 0)

/**
 * Everything the player has: stars, furniture, hearts, the lucky wheel. One plain object. Stars from levels are earned only by
 * improving on a level's best, and spent on areas and furniture. Nothing here touches storage or the clock: whatever depends on
 * time takes `now` (milliseconds) from the caller. [toJson] and [restore] move it to and from a saved string.
 */
class Store {
    val lv = LinkedHashMap<String, Progress>()
    var spent = 0
    /** Stars that did not come from a level: the lucky wheel and the sky. */
    var bonus = 0
    val own = LinkedHashMap<String, String>()
    /** The areas (rooms) of the palaces that were bought. */
    val areas = LinkedHashSet<String>()
    /** The palace being furnished (its id) and the room in it that was open last. */
    var palace = "andalus"
    var room = 0
    var mute = false
    var hearts = HeartRules.MAX
    /** The coins in hand: won levels pay them, hints cost them. */
    var coins = CoinRules.START
    /** When the heart that is coming back started to come (only meaningful while hearts < MAX). */
    var heartTs = 0L

    /** When each of the heart-challenge plays is given back (0 = ready). */
    val chalTs = LongArray(HeartRules.CHALLENGES)
    var wheelLeft = WheelRules.SPINS
    /** When the first spin of the current half hour was made (0 = never). */
    var wheelTs = 0L
    /** The local day (days since 1970) of the last daily reward, -1 before the first. */
    var dailyDay = -1
    /** How many days in a row the reward was taken. */
    var dailyStreak = 0
    /** The local day whose daily puzzle was solved, -1 before the first. */
    var puzzleDay = -1
    var skyTs = 0L
    var skyDay = -1
    var skyToday = 0
    /** A test switch (gear menu): every level and every story room of the palaces is open, so the far countries can be reached at once. */
    var openAll = false
    /** The progress inside levels that were left before their end: level id -> what the game keeps (see [Keep]). The oldest go first. */
    val kept = LinkedHashMap<String, Kept>()

    /** The kinds of game whose short lesson was seen (or that were played before there were lessons). */
    val seen = LinkedHashSet<String>()
    /** How each level went (see [LevelStat]). */
    val stats = LinkedHashMap<String, LevelStat>()
    fun stat(id: String): LevelStat = stats.getOrPut(id) { LevelStat() }
    /** Countries whose album page was completed and paid. */
    val album = LinkedHashSet<String>()
    /** Season id -> a 1 for each of its levels that was won. */
    val season = LinkedHashMap<String, String>()

    fun keep(id: String, k: Kept) {
        kept.remove(id)
        if (k.isEmpty()) return
        kept[id] = k
        while (kept.size > MAX_KEPT) kept.remove(kept.keys.first())
    }

    fun earned(): Int = lv.values.sumOf { it.s }
    fun owns(slotId: String): Boolean = own[slotId]?.isNotEmpty() == true
    fun ownsArea(id: String): Boolean = id in areas
    fun balance(): Int = earned() + bonus - spent
    fun stars(id: String): Int = lv[id]?.s ?: 0
    fun done(id: String): Boolean = stars(id) > 0

    /** Records a finished level. Only an improvement earns stars, so replaying cannot farm them. */
    fun record(id: String, stars: Int): Recorded {
        val st = stars.coerceIn(0, 3)
        val p = lv.getOrPut(id) { Progress(0, 0) }
        val gain = maxOf(0, st - p.s)
        p.n++
        p.s = maxOf(p.s, st)
        return Recorded(gain, p.n == 1)
    }

    /** The first purchase of a place pays; later changes of look are free. */
    fun buy(slot: Slot, variantId: String): BuyResult {
        if (slot.variants.none { it.id == variantId }) return BuyResult(false, reason = "variant")
        if (owns(slot.id)) {
            own[slot.id] = variantId
            return BuyResult(true, free = true)
        }
        val b = balance()
        if (b < slot.cost) return BuyResult(false, reason = "stars", need = slot.cost - b)
        spent += slot.cost
        own[slot.id] = variantId
        return BuyResult(true)
    }

    /** Buying an area (a room or a garden plot) is paid once. */
    fun buyArea(id: String, price: Int): BuyResult {
        if (id in areas) return BuyResult(true, free = true)
        val b = balance()
        if (b < price) return BuyResult(false, reason = "stars", need = price - b)
        spent += price
        areas.add(id)
        return BuyResult(true)
    }

    /** How many places of the room are furnished, and how many there are. */
    fun roomProgress(room: RoomInfo): Pair<Int, Int> = Pair(room.slots.count { owns(it.id) }, room.slots.size)

    /** The same for a whole palace. */
    fun palaceProgress(p: PalaceInfo): Pair<Int, Int> = Pair(p.rooms.sumOf { r -> r.slots.count { owns(it.id) } }, p.slotCount)

    // ---------- hearts ----------
    /** Brings the heart count up to date: one heart per [HeartRules.REGEN_MS] since the clock started. */
    fun refreshHearts(now: Long) {
        if (hearts >= HeartRules.MAX) { hearts = HeartRules.MAX; heartTs = now; return }
        if (hearts < 0) hearts = 0
        if (now < heartTs) { heartTs = now; return }   // the clock of the phone went back
        val gained = ((now - heartTs) / HeartRules.REGEN_MS).toInt()
        if (gained > 0) {
            hearts = minOf(HeartRules.MAX, hearts + gained)
            heartTs = if (hearts >= HeartRules.MAX) now else heartTs + gained * HeartRules.REGEN_MS
        }
    }

    fun heartCount(now: Long): Int { refreshHearts(now); return hearts }

    /** Milliseconds until the next heart comes back (0 when all hearts are there). */
    fun nextHeartMs(now: Long): Long {
        refreshHearts(now)
        return if (hearts >= HeartRules.MAX) 0L else maxOf(0L, heartTs + HeartRules.REGEN_MS - now)
    }

    /** Takes one heart; false when there is none to take. */
    fun loseHeart(now: Long): Boolean {
        refreshHearts(now)
        if (hearts <= 0) return false
        if (hearts >= HeartRules.MAX) heartTs = now
        hearts--
        return true
    }

    fun gainHearts(n: Int, now: Long) {
        refreshHearts(now)
        hearts = minOf(HeartRules.MAX, hearts + maxOf(0, n))
        if (hearts >= HeartRules.MAX) heartTs = now
    }

    // ---------- the heart challenge: two plays, recharged one after the other, twenty minutes each ----------
    private fun chalReady(i: Int, now: Long) = chalTs[i] <= now || chalTs[i] - now > HeartRules.CHALLENGE_REGEN_MS * HeartRules.CHALLENGES   // a clock that went back frees it

    fun challengesLeft(now: Long): Int = chalTs.indices.count { chalReady(it, now) }

    /** Milliseconds until a play is back (0 while one is ready). */
    fun challengeWaitMs(now: Long): Long =
        if (challengesLeft(now) > 0) 0L else chalTs.minOf { it } - now

    /** Uses one play (a win or a loss both use it); false when none is ready. */
    fun useChallenge(now: Long): Boolean {
        val i = chalTs.indices.filter { chalReady(it, now) }.minByOrNull { chalTs[it] } ?: return false
        // one timer at a time: this play starts its twenty minutes when the one already recharging is done
        val start = chalTs.indices.filter { !chalReady(it, now) }.maxOfOrNull { chalTs[it] } ?: now
        chalTs[i] = start + HeartRules.CHALLENGE_REGEN_MS
        return true
    }

    // ---------- coins ----------
    fun gainCoins(n: Int) { coins = minOf(CoinRules.MAX, coins + maxOf(0, n)) }

    /** Takes `n` coins; false, and nothing taken, when there are fewer. */
    fun payCoins(n: Int): Boolean {
        if (n < 0 || coins < n) return false
        coins -= n
        return true
    }

    // ---------- the lucky wheel ----------
    private fun wheelFresh(now: Long) = wheelTs == 0L || now < wheelTs || now - wheelTs >= WheelRules.WINDOW_MS

    fun wheelSpins(now: Long): Int = if (wheelFresh(now)) WheelRules.SPINS else wheelLeft

    /** Milliseconds until the spins are back (0 while there are some left). */
    fun wheelWaitMs(now: Long): Long = if (wheelSpins(now) > 0) 0L else maxOf(0L, wheelTs + WheelRules.WINDOW_MS - now)

    /** Spins the wheel: draws the prize and gives it. Null when no spin is left. */
    fun spin(now: Long, rng: Rng): SpinResult? {
        if (wheelSpins(now) <= 0) return null
        if (wheelFresh(now)) { wheelTs = now; wheelLeft = WheelRules.SPINS }
        wheelLeft--
        val prize = WheelRules.pick(rng)
        val p = WheelRules.prizes[prize]
        when (p.kind) {
            's' -> bonus += p.amount
            'h' -> gainHearts(p.amount, now)
            'c' -> gainCoins(p.amount)
        }
        return SpinResult(prize, WheelRules.sliceFor(prize, rng))
    }

    // ---------- the daily reward ----------
    fun dailyReady(day: Int): Boolean {
        if (dailyDay > day + 1) dailyDay = day   // the phone's date was far ahead and was put right: wait for tomorrow
        return day > dailyDay
    }

    /** The streak that taking the reward on `day` would make: one missed day starts again from 1. */
    fun nextStreak(day: Int): Int = if (day == dailyDay + 1) dailyStreak + 1 else 1

    /** Takes today's reward and returns what was given; empty when it was already taken. */
    fun claimDaily(day: Int, now: Long): List<Gift> {
        if (!dailyReady(day)) return emptyList()
        dailyStreak = nextStreak(day)
        dailyDay = day
        val gifts = DailyRules.WEEK[DailyRules.step(dailyStreak)]
        for (g in gifts) when (g.kind) { 'c' -> gainCoins(g.amount); 's' -> bonus += g.amount; 'h' -> gainHearts(g.amount, now) }
        return gifts
    }

    // ---------- the album ----------
    /** Every place of a country is restored or told: pays once. */
    fun claimAlbum(country: String): Boolean {
        if (country in album || !Heritage.complete(this, country)) return false
        album.add(country)
        gainCoins(Heritage.ALBUM_COINS)
        bonus += Heritage.ALBUM_STARS
        return true
    }

    // ---------- the seasons ----------
    fun seasonDone(s: Season): BooleanArray = (season[s.id] ?: "").let { t -> BooleanArray(s.kind.levels) { t.getOrNull(it) == '1' } }

    /** A level of a season was won: pays the first time. Returns the stars given, 0 when it was won before. */
    fun winSeason(s: Season, k: Int): Int {
        val d = seasonDone(s)
        if (k !in d.indices || d[k]) return 0
        d[k] = true
        season[s.id] = Keep.bits(d)
        while (season.size > 6) season.remove(season.keys.first())
        val stars = Season.STARS + (if (d.all { it }) Season.ALL_STARS else 0)
        bonus += stars
        gainCoins(Season.COINS)
        return stars
    }

    // ---------- the daily puzzle and the heart-challenge timer ----------
    /** A day far ahead means that the phone's date was wrong and was put right: it does not lock the puzzle. */
    fun puzzleSolved(day: Int): Boolean = puzzleDay == day || puzzleDay == day + 1

    /** Pays for today's puzzle once; 0 when it was already paid. */
    fun solvePuzzle(day: Int): Int {
        if (puzzleSolved(day)) return 0
        puzzleDay = day
        gainCoins(DailyRules.PUZZLE_COINS)
        return DailyRules.PUZZLE_COINS
    }

    /** Milliseconds until the next recharging play is back (0 when none is recharging). */
    fun nextChallengeMs(now: Long): Long =
        chalTs.indices.filter { !chalReady(it, now) }.minOfOrNull { chalTs[it] - now } ?: 0L

    // ---------- the sky ----------
    /** A tap on a small cloud or a boat: true when it dropped a star (and the star is already in the balance). */
    fun skyTap(now: Long, rng: Rng): Boolean {
        val day = (now / SkyRules.DAY_MS).toInt()
        if (day != skyDay) { skyDay = day; skyToday = 0 }
        if (skyToday >= SkyRules.DAILY_MAX) return false
        if (skyTs != 0L && now >= skyTs && now - skyTs < SkyRules.COOLDOWN_MS) return false
        if ((rng.next() * 1000.0).toInt() >= SkyRules.CHANCE_PER_MILLE) return false
        skyTs = now
        skyToday++
        bonus++
        return true
    }

    fun toJson(): String {
        val lvm = LinkedHashMap<String, Any?>()
        for ((k, p) in lv) lvm[k] = linkedMapOf<String, Any?>("s" to p.s, "n" to p.n)
        return Json.write(
            linkedMapOf<String, Any?>(
                "v" to VERSION, "lv" to lvm, "spent" to spent, "bonus" to bonus, "own" to own, "areas" to areas.toList(),
                "pal" to palace, "room" to room, "mute" to mute,
                "co" to coins, "hp" to hearts, "hts" to heartTs, "wl" to wheelLeft, "wts" to wheelTs,
                "cts" to chalTs.toList(), "sts" to skyTs, "sd" to skyDay, "st" to skyToday, "oa" to openAll, "dd" to dailyDay, "ds" to dailyStreak, "pd" to puzzleDay, "kp" to kept,
                "hw" to seen.toList(), "sc" to stats.mapValues { it.value.text() }, "ab" to album.toList(), "ev" to season
            )
        )
    }

    companion object {
        const val VERSION = 2
        const val MAX_KEPT = 40

        /** True when the text is a saved game (used before a backup replaces the progress). */
        fun isSave(text: String): Boolean = try {
            val o = J(Json.parse(text))
            val v = o["v"].int(-1)
            (v == 1 || v == VERSION) && o["lv"].raw is Map<*, *>
        } catch (e: Exception) { false }

        /** Accepts anything read from storage; returns a clean state and never throws. Version 1 saves (before hearts) still load. */
        fun restore(text: String?): Store {
            val s = Store()
            if (text == null) return s
            val o = try { J(Json.parse(text)) } catch (e: Exception) { return s }
            val v = o["v"].int(-1)
            if ((v != 1 && v != VERSION) || o["lv"].raw !is Map<*, *>) return s
            for (id in o["lv"].keys) {
                val p = o["lv"][id]
                val st = p["s"].int(-1)
                if (st in 0..3) s.lv[id] = Progress(st, maxOf(1, p["n"].int(0)))
            }
            for (k in o["own"].keys) {
                val x = o["own"][k].raw
                if (x is String) s.own[k] = x
            }
            for (a in o["areas"].list) (a.raw as? String)?.let { s.areas.add(it) }
            s.spent = maxOf(0, o["spent"].int(0))
            s.bonus = maxOf(0, o["bonus"].int(0))
            s.palace = o["pal"].str("andalus")
            s.room = maxOf(0, o["room"].int(0))
            s.mute = o["mute"].truthy
            s.coins = o["co"].int(CoinRules.START).coerceIn(0, CoinRules.MAX)
            s.hearts = o["hp"].int(HeartRules.MAX).coerceIn(0, HeartRules.MAX)
            s.heartTs = maxOf(0L, o["hts"].long(0L))
            s.wheelLeft = o["wl"].int(WheelRules.SPINS).coerceIn(0, WheelRules.SPINS)
            s.wheelTs = maxOf(0L, o["wts"].long(0L))
            for ((i, x) in o["cts"].list.withIndex()) if (i < s.chalTs.size) s.chalTs[i] = maxOf(0L, x.long(0L))
            s.skyTs = maxOf(0L, o["sts"].long(0L))
            s.skyDay = o["sd"].int(-1)
            s.skyToday = maxOf(0, o["st"].int(0))
            s.openAll = o["oa"].truthy
            s.dailyDay = o["dd"].int(-1)
            s.dailyStreak = maxOf(0, o["ds"].int(0))
            s.puzzleDay = o["pd"].int(-1)
            for (x in o["hw"].list) (x.raw as? String)?.let { s.seen.add(it) }
            for (k in o["sc"].keys) (o["sc"][k].raw as? String)?.let { t -> LevelStat.parse(t)?.let { s.stats[k] = it } }
            for (x in o["ab"].list) (x.raw as? String)?.let { s.album.add(it) }
            for (k in o["ev"].keys) (o["ev"][k].raw as? String)?.let { s.season[k] = it }
            for (k in o["kp"].keys) { val x = o["kp"][k]; if (x.raw is Map<*, *>) s.keep(k, x.keys.associateWith { x[it].raw }) }
            if (s.balance() < 0) s.spent = s.earned() + s.bonus   // a damaged save must not leave a negative balance
            return s
        }
    }
}

/**
 * Which level comes next and what is unlocked. A level opens when the one before it has a star; the map and the palace of a
 * country (a chapter) open with the first level of the chapter.
 */
class Campaign(private val levels: List<Level>) {
    companion object {
        /** The kinds of level that came later, between levels that players had already finished; the ids of the levels of tools/world start with X. */
        val LATER = setOf(LevelType.PLANKS, LevelType.PATH, LevelType.ROPES, LevelType.BANDS, LevelType.CUBES, LevelType.WOOL, LevelType.TILES)
    }

    fun unlocked(store: Store, i: Int): Boolean =
        i == 0 || (i > 0 && i < levels.size && (store.openAll || store.done(levels[i - 1].id) ||
            // a level added later in front of a finished one does not lock it again
            (added(i - 1) && store.done(levels[i].id))))

    private fun added(i: Int) = levels[i].type in LATER || levels[i].id.startsWith("X")

    /** An added level the player had already gone past before it came. */
    private fun passed(store: Store, i: Int): Boolean {
        var j = i
        while (j < levels.size && added(j)) j++
        return j > i && j < levels.size && store.done(levels[j].id)
    }
    fun indexOf(id: String): Int = levels.indexOfFirst { it.id == id }

    /**
     * The level to play next: the first one not yet finished, -1 when everything is done. Levels added behind the player do
     * not call him back until he has finished the rest.
     */
    fun current(store: Store): Int {
        for (i in levels.indices) if (!store.done(levels[i].id) && !passed(store, i)) return i
        for (i in levels.indices) if (!store.done(levels[i].id)) return i
        return -1
    }

    fun chapterStart(ch: Int): Int = levels.indexOfFirst { it.ch == ch }
    /** One past the last level of the chapter (-1 when there is no such chapter). */
    fun chapterEnd(ch: Int): Int { val i = levels.indexOfLast { it.ch == ch }; return if (i < 0) -1 else i + 1 }
    fun chapterSize(ch: Int): Int = levels.count { it.ch == ch }
    fun chapterStars(store: Store, ch: Int): Int = levels.filter { it.ch == ch }.sumOf { store.stars(it.id) }
    fun chapterCount(): Int = (levels.maxOfOrNull { it.ch } ?: -1) + 1

    /** The palace of a country (a chapter) is reached when the first level of the chapter is unlocked. */
    fun roomOpen(store: Store, room: Int): Boolean {
        val i = chapterStart(room)
        // a country that was begun before others were put in front of it stays open
        return i >= 0 && (unlocked(store, i) || (i > 0 && added(i - 1) && chapterDone(store, room) > 0))
    }

    /** How many levels of the chapter have a star. */
    fun chapterDone(store: Store, ch: Int): Int = levels.count { it.ch == ch && store.done(it.id) }

    /** How many finished levels of its country a story room asks for (`unlock` is a fraction of the chapter). */
    fun levelsNeeded(ch: Int, unlock: Double): Int = if (unlock <= 0.0) 0 else minOf(chapterSize(ch), ceil(unlock * chapterSize(ch) - 1e-9).toInt())

    /**
     * Is a room of the palace of chapter `ch` open? A story room opens with the levels of the country (`unlock` = the fraction of them that must be
     * finished, 0 = the palace itself); an area opens when it has been bought (`bought`) and the palace is reached.
     */
    fun roomOpen(store: Store, ch: Int, room: RoomInfo, bought: Boolean): Boolean {
        if (!roomOpen(store, ch)) return false
        if (room.area) return bought
        return store.openAll || chapterDone(store, ch) >= levelsNeeded(ch, room.unlock)
    }

    fun totalStars(): Int = levels.size * 3
}
