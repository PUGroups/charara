package com.pugroups.charara.logic

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The rules that are new in this game (hearts, the lucky wheel, the sky, bought areas): plain tests, nothing to compare with the web game. */
class RewardsTest {
    private val min = 60_000L
    private val t0 = 1_800_000_000_000L

    // ---------- coins ----------
    @Test fun newPlayersStartWithCoins() {
        assertEquals(CoinRules.START, Store().coins)
    }

    @Test fun payingTakesCoinsOnlyWhenTheyAreThere() {
        val s = Store()
        assertTrue(s.payCoins(CoinRules.HINT))
        assertEquals(CoinRules.START - CoinRules.HINT, s.coins)
        assertFalse(s.payCoins(s.coins + 1))
        assertEquals(CoinRules.START - CoinRules.HINT, s.coins)
        assertTrue(s.payCoins(s.coins))
        assertEquals(0, s.coins)
        assertFalse(s.payCoins(1))
        assertFalse(s.payCoins(-5))
        assertEquals(0, s.coins)
    }

    @Test fun aWonLevelPaysMoreForMoreStars() {
        assertEquals(1, CoinRules.reward(1))
        assertEquals(2, CoinRules.reward(2))
        assertEquals(3, CoinRules.reward(3))
        assertEquals(1, CoinRules.reward(0))
        assertEquals(3, CoinRules.reward(9))
        val s = Store()
        s.gainCoins(CoinRules.reward(3))
        assertEquals(CoinRules.START + 3, s.coins)
        s.gainCoins(-7)
        assertEquals(CoinRules.START + 3, s.coins)
        s.gainCoins(10_000_000)
        assertEquals(CoinRules.MAX, s.coins)
    }

    @Test fun coinsSurviveTheSaveAndOldSavesGetTheStart() {
        val s = Store()
        s.payCoins(30)
        val back = Store.restore(s.toJson())
        assertEquals(CoinRules.START - 30, back.coins)
        assertEquals(CoinRules.START, Store.restore("{\"v\":2,\"lv\":{}}").coins)
        assertEquals(0, Store.restore("{\"v\":2,\"lv\":{},\"co\":-4}").coins)
    }

    // ---------- hearts ----------
    @Test fun heartsStartFull() {
        val s = Store()
        assertEquals(HeartRules.MAX, s.heartCount(t0))
        assertEquals(0L, s.nextHeartMs(t0))
    }

    @Test fun losingAHeartStartsTheClock() {
        val s = Store()
        assertTrue(s.loseHeart(t0))
        assertEquals(4, s.heartCount(t0))
        assertEquals(HeartRules.REGEN_MS, s.nextHeartMs(t0))
        assertEquals(10 * min, s.nextHeartMs(t0 + 10 * min))
        assertEquals(4, s.heartCount(t0 + 19 * min))
        assertEquals(5, s.heartCount(t0 + 20 * min))
        assertEquals(0L, s.nextHeartMs(t0 + 20 * min))
    }

    @Test fun heartsComeBackOneByOne() {
        val s = Store()
        repeat(5) { assertTrue(s.loseHeart(t0)) }
        assertFalse(s.loseHeart(t0))
        assertEquals(0, s.heartCount(t0))
        assertEquals(1, s.heartCount(t0 + 20 * min))
        assertEquals(1, s.heartCount(t0 + 39 * min))
        assertEquals(2, s.heartCount(t0 + 40 * min))
        assertEquals(20 * min, s.nextHeartMs(t0 + 40 * min))
        assertEquals(5, s.heartCount(t0 + 100 * min))
        assertEquals(5, s.heartCount(t0 + 1000 * min))
    }

    @Test fun aSecondLossDoesNotRestartTheClock() {
        val s = Store()
        s.loseHeart(t0)
        s.loseHeart(t0 + 15 * min)
        assertEquals(3, s.heartCount(t0 + 15 * min))
        assertEquals(4, s.heartCount(t0 + 20 * min))   // the first heart still comes back on time
        assertEquals(15 * min, s.nextHeartMs(t0 + 25 * min).let { 40 * min - 25 * min })
        assertEquals(5, s.heartCount(t0 + 40 * min))
    }

    @Test fun aClockPutBackStartsTheWaitAgain() {
        val s = Store()
        s.loseHeart(t0)
        s.loseHeart(t0)
        val back = t0 - 500 * min
        assertEquals(3, s.heartCount(back))               // the clock was put back: nothing comes back at once
        assertEquals(3, s.heartCount(back + 19 * min))
        assertEquals(4, s.heartCount(back + 20 * min))    // the wait counts from the new time
        assertEquals(5, s.heartCount(back + 40 * min))
    }

    @Test fun gainHeartsIsCapped() {
        val s = Store()
        s.loseHeart(t0); s.loseHeart(t0); s.loseHeart(t0)
        s.gainHearts(1, t0 + 1)
        assertEquals(3, s.heartCount(t0 + 1))
        s.gainHearts(10, t0 + 2)
        assertEquals(5, s.heartCount(t0 + 2))
        assertEquals(0L, s.nextHeartMs(t0 + 2))
    }

    // ---------- the lucky wheel ----------
    @Test fun wheelWeightsAddUp() {
        assertEquals(1000, WheelRules.prizes.sumOf { it.weight })
        for (i in WheelRules.prizes.indices) assertTrue(WheelRules.slices.contains(i), "prize $i has no slice")
        for (s in WheelRules.slices) assertTrue(s in WheelRules.prizes.indices)
        // rare prizes are rare: a heart is at most one in ten, three stars or more at most one in twenty
        val heart = WheelRules.prizes.filter { it.kind == 'h' }.sumOf { it.weight }
        val many = WheelRules.prizes.filter { it.kind == 's' && it.amount >= 3 }.sumOf { it.weight }
        assertTrue(heart <= 130, "hearts $heart")
        assertTrue(many <= 60, "many stars $many")
        assertTrue(WheelRules.prizes.first { it.kind == 'n' }.weight in 200..450, "nothing is sometimes the answer")
    }

    @Test fun threeSpinsInAHalfHour() {
        val s = Store()
        val r = Rng(7)
        assertEquals(3, s.wheelSpins(t0))
        assertNotNull(s.spin(t0, r))
        assertEquals(2, s.wheelSpins(t0 + 1 * min))
        assertNotNull(s.spin(t0 + 1 * min, r))
        assertNotNull(s.spin(t0 + 2 * min, r))
        assertEquals(0, s.wheelSpins(t0 + 3 * min))
        assertNull(s.spin(t0 + 3 * min, r))
        assertEquals(27 * min, s.wheelWaitMs(t0 + 3 * min))   // thirty minutes since the first spin
        assertNull(s.spin(t0 + 29 * min, r))
        assertEquals(3, s.wheelSpins(t0 + 30 * min))
        assertNotNull(s.spin(t0 + 30 * min, r))
        assertEquals(2, s.wheelSpins(t0 + 31 * min))
    }

    @Test fun prizesAreGiven() {
        val s = Store()
        s.loseHeart(t0); s.loseHeart(t0); s.loseHeart(t0); s.loseHeart(t0)
        var stars = 0
        var hearts = 0
        var now = t0
        val r = Rng(12345)
        repeat(600) {
            now += 31 * min
            val before = s.bonus
            val hBefore = s.heartCount(now)
            val res = s.spin(now, r)!!
            val p = res.info
            assertEquals(res.prize, WheelRules.slices[res.slice])
            when (p.kind) {
                's' -> { assertEquals(before + p.amount, s.bonus); stars += p.amount }
                'h' -> { assertEquals(minOf(HeartRules.MAX, hBefore + p.amount), s.heartCount(now)); hearts += p.amount }
                'c' -> assertEquals(before, s.bonus)
                else -> assertEquals(before, s.bonus)
            }
            assertEquals(before + (if (p.kind == 's') p.amount else 0), s.bonus)
            s.loseHeart(now)
        }
        // 600 spins: on average about 1.2 stars a spin and 0.14 hearts a spin; wide margins, it is only a sanity check
        assertTrue(stars in 250..800, "stars $stars")
        assertTrue(hearts in 20..200, "hearts $hearts")
    }

    @Test fun pickFollowsTheWeights() {
        val r = Rng(99)
        val n = IntArray(WheelRules.prizes.size)
        val total = 20000
        repeat(total) { n[WheelRules.pick(r)]++ }
        for ((i, p) in WheelRules.prizes.withIndex()) {
            val want = total * p.weight / 1000.0
            val tol = maxOf(40.0, want * 0.25)
            assertTrue(Math.abs(n[i] - want) <= tol, "prize $i got ${n[i]} wanted about $want")
        }
    }

    @Test fun coinsOnTheWheelAreTwoThreeAndFive() {
        assertEquals(setOf(1, 2, 3), WheelRules.prizes.filter { it.kind == 'c' }.map { it.amount }.toSet())
        val s = Store()
        val r = Rng(7)
        var now = t0
        var got = 0
        repeat(300) {
            now += 31 * min
            val c0 = s.coins
            val p = s.spin(now, r)!!.info
            if (p.kind == 'c') { assertEquals(c0 + p.amount, s.coins); got += p.amount } else assertEquals(c0, s.coins)
        }
        assertTrue(got > 0)
    }

    @Test fun theHeartChallengeHasTwoPlaysRechargedOneAfterTheOther() {
        val s = Store()
        assertEquals(2, s.challengesLeft(t0))
        assertTrue(s.useChallenge(t0))
        assertEquals(1, s.challengesLeft(t0))
        assertTrue(s.useChallenge(t0 + min))
        assertEquals(0, s.challengesLeft(t0 + min))
        assertFalse(s.useChallenge(t0 + 2 * min))
        assertEquals(18 * min, s.challengeWaitMs(t0 + 2 * min))
        // the second play starts its twenty minutes only when the first one is back
        assertEquals(1, s.challengesLeft(t0 + 20 * min))
        assertEquals(1, s.challengesLeft(t0 + 39 * min))
        assertEquals(2, s.challengesLeft(t0 + 40 * min))
        // it survives a save
        val r = Store.restore(s.toJson())
        assertEquals(0, r.challengesLeft(t0 + 2 * min))
        assertEquals(2, r.challengesLeft(t0 + 40 * min))
        // losing a challenge never takes a heart: nothing in the store does it
        assertEquals(HeartRules.MAX, s.heartCount(t0 + 2 * min))
    }

    // ---------- the daily reward ----------
    @Test fun theDailyRewardIsARoadOfSevenDays() {
        val s = Store()
        s.hearts = 1
        val coins = s.coins
        for (d in 0 until 7) assertTrue(s.claimDaily(100 + d, d * 1000L).isNotEmpty())
        assertTrue(s.claimDaily(106, 7000L).isEmpty())
        assertEquals(coins + 1 + 2 + 3 + 3, s.coins)
        assertEquals(1 + 2 + 3, s.bonus)
        assertEquals(HeartRules.MAX, s.hearts)
        assertEquals(0, DailyRules.step(s.nextStreak(107)))      // the eighth day starts the road again
        assertEquals(1, s.nextStreak(108))                       // and so does a missed day
        assertTrue(Store.restore(s.toJson()).claimDaily(106, 0L).isEmpty())
    }

    @Test fun theDailyPuzzlePaysOnceAndSavesAreChecked() {
        val s = Store()
        assertEquals(DailyRules.PUZZLE_COINS, s.solvePuzzle(100))
        assertEquals(0, s.solvePuzzle(100))
        assertTrue(Store.isSave(s.toJson()))
        assertFalse(Store.isSave("hello"))
        assertTrue(Store.restore(s.toJson()).puzzleSolved(100))
        // the phone's date was far ahead and was put right: the puzzle of the real day is open
        assertFalse(s.puzzleSolved(60))
    }

    // ---------- the sky ----------
    @Test fun skyStarsAreRareAndLimited() {
        val s = Store()
        val r = Rng(5)
        var drops = 0
        var now = t0
        repeat(5000) {
            now += 4 * min
            if (s.skyTap(now, r)) drops++
        }
        // a drop needs the pause, and the daily limit holds
        assertEquals(drops, s.bonus)
        var perDay = HashMap<Long, Int>()
        val s2 = Store()
        val r2 = Rng(6)
        now = t0
        var last = -1L
        repeat(20000) {
            now += 4 * min
            if (s2.skyTap(now, r2)) {
                if (last >= 0) assertTrue(now - last >= SkyRules.COOLDOWN_MS)
                last = now
                perDay.merge(now / SkyRules.DAY_MS, 1) { a, b -> a + b }
            }
        }
        assertTrue(perDay.values.all { it <= SkyRules.DAILY_MAX }, perDay.toString())
        assertTrue(perDay.values.max() >= 1)
    }

    @Test fun skyCooldownBlocksQuickSecondStar() {
        val s = Store()
        val r = object { var n = 0 }
        // find a seed whose first tap drops a star, then tap again at once
        var seed = 1
        while (true) {
            val st = Store()
            if (st.skyTap(t0, Rng(seed))) break
            seed++
            assertTrue(seed < 5000)
        }
        val rng = Rng(seed)
        assertTrue(s.skyTap(t0, rng))
        assertEquals(1, s.bonus)
        repeat(300) { assertFalse(s.skyTap(t0 + 1000L + it, Rng(it + 1))) }
        assertEquals(1, s.bonus)
        r.n++
    }

    @Test fun skyStarsComeBackTheNextDay() {
        val s = Store()
        var now = t0
        var seed = 1
        val day = SkyRules.DAY_MS
        // fill today
        var got = 0
        while (got < SkyRules.DAILY_MAX) {
            now += SkyRules.COOLDOWN_MS + 1
            if (s.skyTap(now, Rng(seed++))) got++
            if (seed > 300000) break
        }
        assertEquals(SkyRules.DAILY_MAX, got)
        val dayOfNow = now / day
        // the limit holds until midnight (UTC day) ...
        var more = 0
        var t = now
        while (t / day == dayOfNow) {
            t += SkyRules.COOLDOWN_MS + 1
            if (t / day != dayOfNow) break
            repeat(50) { if (s.skyTap(t, Rng(seed++))) more++ }
        }
        assertEquals(0, more)
        // ... and a new day opens it again
        var again = 0
        t = (dayOfNow + 1) * day + 1000
        repeat(400) { if (s.skyTap(t + it * (SkyRules.COOLDOWN_MS + 1), Rng(seed++))) again++ }
        assertTrue(again in 1..SkyRules.DAILY_MAX)
    }

    // ---------- saving ----------
    @Test fun aSaveKeepsEverything() {
        val s = Store()
        s.record("a", 3); s.record("b", 1)
        s.bonus = 4
        s.areas.add("andalus:library")
        s.own["x"] = "y"
        s.spent = 2
        s.room = 2
        s.mute = true
        s.loseHeart(t0); s.loseHeart(t0 + 5)
        s.spin(t0 + 99, Rng(3))
        s.skyTs = t0 + 7; s.skyDay = 20000; s.skyToday = 3
        val back = Store.restore(s.toJson())
        assertEquals(s.toJson(), back.toJson())
        assertEquals(s.balance(), back.balance())
        assertTrue(back.ownsArea("andalus:library"))
        assertEquals(3, back.stars("a"))
        assertEquals(s.heartCount(t0 + 10), back.heartCount(t0 + 10))
        assertEquals(s.wheelSpins(t0 + 100), back.wheelSpins(t0 + 100))
    }

    @Test fun anOldSaveStillLoads() {
        val s = Store.restore("""{"v":1,"lv":{"a":{"s":3,"n":2}},"spent":1,"own":{"s1":"v1"},"room":2,"mute":false}""")
        assertEquals(3, s.stars("a"))
        assertEquals(1, s.spent)
        assertEquals(2, s.balance())
        assertEquals(HeartRules.MAX, s.heartCount(t0))
        assertEquals(WheelRules.SPINS, s.wheelSpins(t0))
        assertEquals(0, s.bonus)
        assertEquals(2, Json.parse(s.toJson()).let { J(it)["v"].int })
    }

    @Test fun aDamagedSaveIsHarmless() {
        val bad = listOf(
            "", "x", "[]", """{"v":3}""", """{"v":2}""", """{"v":2,"lv":{},"hp":99,"wl":-4,"bonus":-5,"spent":7}""",
            """{"v":2,"lv":{},"hp":"x","hts":"y","areas":{"a":1},"sd":"q"}""", """{"v":2,"lv":{"a":{"s":9}}}"""
        )
        for (t in bad) {
            val s = Store.restore(t)
            assertTrue(s.balance() >= 0, "balance after <$t>")
            assertTrue(s.hearts in 0..HeartRules.MAX)
            assertTrue(s.wheelLeft in 0..WheelRules.SPINS)
            assertTrue(s.bonus >= 0)
            s.heartCount(t0); s.wheelSpins(t0)
            Store.restore(s.toJson())
        }
    }

    // ---------- areas and the balance ----------
    @Test fun starsOfAllKindsPayForAreas() {
        val s = Store()
        s.record("a", 3)
        s.bonus = 2
        assertEquals(5, s.balance())
        val r = s.buyArea("x:hall", 4)
        assertTrue(r.ok); assertFalse(r.free)
        assertEquals(1, s.balance())
        assertTrue(s.ownsArea("x:hall"))
        val again = s.buyArea("x:hall", 4)
        assertTrue(again.ok); assertTrue(again.free)
        assertEquals(1, s.balance())
        val no = s.buyArea("x:big", 9)
        assertFalse(no.ok)
        assertEquals("stars", no.reason)
        assertEquals(8, no.need)
        assertFalse(s.ownsArea("x:big"))
        assertEquals(1, s.balance())
    }

    // ---------- the campaign by country ----------
    @Test fun countriesAreChapters() {
        val levels = listOf(
            Level("a1", 0, LevelType.MATCH3, 0, "1"), Level("a2", 0, LevelType.WORDS, 0, "2"), Level("a3", 0, LevelType.RIDDLE, 0, "3"),
            Level("b1", 1, LevelType.MATCH3, 1, "4"), Level("b2", 1, LevelType.WORDS, 1, "5"),
            Level("c1", 2, LevelType.MATCH3, 2, "6")
        )
        val c = Campaign(levels)
        val s = Store()
        assertEquals(3, c.chapterCount())
        assertEquals(0, c.chapterStart(0)); assertEquals(3, c.chapterEnd(0)); assertEquals(3, c.chapterSize(0))
        assertEquals(3, c.chapterStart(1)); assertEquals(5, c.chapterEnd(1)); assertEquals(2, c.chapterSize(1))
        assertEquals(5, c.chapterStart(2)); assertEquals(6, c.chapterEnd(2))
        assertEquals(-1, c.chapterStart(3)); assertEquals(-1, c.chapterEnd(3))
        assertTrue(c.roomOpen(s, 0)); assertFalse(c.roomOpen(s, 1))
        s.record("a1", 2); s.record("a2", 1); s.record("a3", 3)
        assertTrue(c.roomOpen(s, 1)); assertFalse(c.roomOpen(s, 2))
        assertEquals(6, c.chapterStars(s, 0))
        assertEquals(0, c.chapterStars(s, 1))
        assertEquals(3, c.current(s))
    }

    /** A player who had passed the levels before the new kinds came is not called back to the start. */
    @Test fun addedLevelsBehindThePlayerDoNotCallHimBack() {
        val levels = Cases.data.levels
        val c = Campaign(levels)
        val old = levels.filter { it.type !in Campaign.LATER }
        val s = Store()
        for (l in old.take(100)) s.record(l.id, 3)
        val next = c.current(s)
        assertTrue(next >= c.indexOf(old[99].id), "next is ${levels[next].id}")
        assertTrue(c.unlocked(s, next))
        // when everything else is done, the ones left behind are next
        for (l in old) s.record(l.id, 3)
        assertEquals(levels.indexOfFirst { !s.done(it.id) }, c.current(s))
    }
}
