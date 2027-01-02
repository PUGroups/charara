package com.pugroups.charara.logic

import java.time.LocalDate
import java.time.chrono.HijrahDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SeasonTest {
    private fun day(s: String) = LocalDate.parse(s).toEpochDay().toInt()

    @Test fun daysAgreeWithTheCalendar() {
        for (y in 1448..1470) {
            fun d(m: Int, x: Int) = LocalDate.from(HijrahDate.of(y, m, x)).toEpochDay().toInt()
            assertEquals("ramadan$y", Season.at(d(9, 1))!!.id)
            assertEquals("ramadan$y", Season.at(d(10, 1) - 1)!!.id)
            assertEquals("fitr$y", Season.at(d(10, 1))!!.id)
            assertNull(Season.at(d(10, 6)))
            assertNull(Season.at(d(12, 8)))
            assertEquals("adha$y", Season.at(d(12, 10))!!.id)
            assertNull(Season.at(d(12, 14)))
        }
        assertNull(Season.at(day("2026-12-26")))
        assertEquals("ramadan1448", Season.at(day("2027-02-08"))!!.id)
    }

    @Test fun aLevelOpensEveryDay() {
        for (d in day("2027-02-08") until day("2035-01-01")) {
            val s = Season.at(d) ?: continue
            assertTrue(s.open(d) >= 1 && s.daysLeft(d) >= 0)
            if (s.daysLeft(d) == 0) assertEquals(s.kind.levels, s.open(d))
        }
        assertEquals(1, Season.at(day("2027-02-08"))!!.open(day("2027-02-08")))
    }

    @Test fun contentIsSound() {
        val c = SeasonContent
        for (t in c.ramadan + c.fitr + c.adha) assertEquals(t.name, emptyList<String>(), Trivia.validate(t))
        for (q in c.nights + c.fitrRiddles + c.adhaRiddles) assertEquals(q.name, emptyList<String>(), Quiz.validate(q))
    }

    @Test fun levelsExistAndDiffer() {
        val d = Cases.data
        for (kind in Season.Kind.values()) for (y in 1448..1452) {
            val s = Season(kind, y, 0, 30)
            val all = (0 until kind.levels).map { s.level(it, d) }
            assertTrue(all.zipWithNext().none { (a, b) -> a.type == b.type })
            for (l in all) when (l.type) {
                LevelType.TRIVIA -> assertNotNull(s.trivia(l.ref)); LevelType.RIDDLE -> assertNotNull(s.riddles(l.ref))
                LevelType.HIDDEN -> assertNotNull(d.hidden[l.ref]); LevelType.PICS -> assertNotNull(d.puzzles.pics[l.ref])
                LevelType.PROVERB -> assertNotNull(d.puzzles.proverbs[l.ref]); LevelType.WORDS -> assertNotNull(d.words[l.ref])
                else -> assertTrue(l.ref in 0 until 26)
            }
        }
    }

    @Test fun seasonsPayOnce() {
        val st = Store(); val s = Season(Season.Kind.FITR, 1448, 0, 5)
        for (k in 0 until 4) assertEquals(1, st.winSeason(s, k))
        assertEquals(0, st.winSeason(s, 2))
        val r = Store.restore(st.toJson())
        assertEquals(1 + Season.ALL_STARS, r.winSeason(s, 4))
        assertTrue(r.seasonDone(s).all { it })
        assertEquals(st.coins + Season.COINS, r.coins)
        assertFalse(r.seasonDone(Season(Season.Kind.FITR, 1449, 0, 5)).any { it })
    }

    @Test fun albumHasAPageForEveryCountryAndPaysOnce() {
        val d = Cases.data
        for (c in d.countries) assertTrue(c.id, Heritage.of(c.theme).isNotEmpty())
        assertEquals(Heritage.sites.size, d.countries.sumOf { Heritage.of(it.theme).size })
        val st = Store(); st.bonus = 500
        assertFalse(st.claimAlbum("andalus"))
        for (s in Heritage.of("andalus")) while (Heritage.buy(st, s)) { }
        val b = st.balance()
        assertTrue(st.claimAlbum("andalus")); assertFalse(st.claimAlbum("andalus"))
        assertEquals(b + Heritage.ALBUM_STARS, st.balance())
        assertFalse(Store.restore(st.toJson()).claimAlbum("andalus"))
    }

    @Test fun statsAddUpAndAreSaved() {
        val d = Cases.data; val st = Store()
        st.stat(d.levels[3].id).apply { tries = 4; lost = 3; hints = 1; secs = 130 }
        st.stat(d.levels[5].id).apply { tries = 1; won = 1 }
        st.stat(d.levels[7].id).apply { tries = 2; left = 1 }
        val r = Store.restore(st.toJson())
        assertEquals(listOf(3, 7), Stats.hardest(r, d))
        assertEquals(7, Stats.total(r).tries)
        assertTrue(Stats.letter(r, d, "x").contains(d.levels[3].name))
        for (l in d.levels) r.stat(l.id).apply { tries = 9; lost = 9; hints = 9 }
        assertTrue(Stats.letter(r, d, "x").length < 9000)
        assertNull(LevelStat.parse("1,2")); assertNull(LevelStat.parse("1,2,3,4,5,6,-7"))
        assertTrue("" + r.toJson().length, r.toJson().length < 250_000)
    }
}
