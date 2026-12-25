package com.pugroups.charara.logic

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/** The contest levels: the rules of play and every question in the data. */
class TriviaTest {
    private val data get() = Cases.data

    private fun level(n: Int = 6) = TriviaLevel("اختبار", "موضوع", (0 until n).map { TriviaQ("سؤال $it", listOf("الصحيح $it", "خطأ أ$it", "خطأ ب$it", "خطأ ج$it"), "شرح $it") })

    @Test fun everyContestLevelIsSound() {
        assertTrue(data.trivia.size >= 16, "the contest levels are missing")
        for ((i, t) in data.trivia.withIndex()) assertEquals(emptyList(), Trivia.validate(t), "contest level $i ${t.name}")
        val names = data.trivia.map { it.name }
        assertEquals(names.size, names.toSet().size, "two contest levels have the same name")
    }

    @Test fun everyLevelOfTheCampaignThatIsAContestPointsAtOne() {
        val used = data.levels.filter { it.type == LevelType.TRIVIA }
        assertTrue(used.isNotEmpty())
        for (l in used) assertTrue(l.ref in data.trivia.indices, "level ${l.id} points at a missing contest")
        // each contest is used by exactly one level and carries the name of that level
        assertEquals(used.size, used.map { it.ref }.toSet().size)
        for (l in used) assertEquals(data.trivia[l.ref].name, l.name)
    }

    @Test fun theRightAnswerIsNotAlwaysInTheSamePlace() {
        val places = HashSet<Int>()
        for (t in data.trivia) for (seed in listOf(3, 4)) {
            val s = Trivia.create(t, seed)
            do places.add(Trivia.rightPlace(s)) while (run { s.solved = true; Trivia.next(s) })
        }
        assertEquals(setOf(0, 1, 2, 3), places)
    }

    @Test fun theOrderOfTheOptionsIsAlwaysTheSameForTheSameQuestion() {
        for (seed in 1..5) for (i in 0 until 6) {
            val a = Trivia.orderOf(seed, i).toList()
            assertEquals(a, Trivia.orderOf(seed, i).toList())
            assertEquals(setOf(0, 1, 2, 3), a.toSet())
        }
    }

    @Test fun aWrongTouchCrossesTheOptionOutAndTheRightOneEndsTheQuestion() {
        val s = Trivia.create(level(), 7)
        val right = Trivia.rightPlace(s)
        val wrongPlace = (0 until 4).first { it != right }
        assertEquals("wrong", Trivia.pick(s, wrongPlace).r)
        assertEquals(1, s.wrong)
        assertTrue(s.out[wrongPlace])
        assertEquals("again", Trivia.pick(s, wrongPlace).r, "an option that is crossed out does nothing")
        assertEquals(1, s.wrong)
        assertEquals("right", Trivia.pick(s, right).r)
        assertTrue(s.solved)
        assertEquals(1, s.right)
        assertEquals("again", Trivia.pick(s, right).r, "after the answer nothing is counted")
        assertEquals(1, s.wrong)
    }

    @Test fun aHintCrossesTwoWrongOptionsOutButNeverLeavesOnlyTheRightOne() {
        val s = Trivia.create(level(), 11)
        assertEquals(2, Trivia.hint(s))
        assertEquals(2, s.out.count { it })
        assertFalse(s.out[Trivia.rightPlace(s)])
        assertEquals(1, s.hints)
        // one wrong option and the right one are left: a hint would give the answer away, so it does nothing
        assertEquals(0, Trivia.hint(s))
        assertEquals(1, s.hints)
        assertEquals(2, (0 until 4).count { !s.out[it] })
    }

    @Test fun aHintAfterAWrongTouchCrossesOnlyOneOption() {
        val s = Trivia.create(level(), 12)
        val right = Trivia.rightPlace(s)
        Trivia.pick(s, (0 until 4).first { it != right })
        assertEquals(1, Trivia.hint(s))
        assertEquals(2, s.out.count { it })
        assertEquals(0, Trivia.hint(s))
        assertFalse(s.out[right])
    }

    @Test fun mistakesAndHintsCostStars() {
        val t = level(6)
        fun play(wrongs: Int, hints: Int): Int {
            val s = Trivia.create(t, 5)
            var w = wrongs
            var h = hints
            do {
                if (h > 0 && Trivia.hint(s) > 0) h--
                else if (w > 0) { Trivia.pick(s, (0 until 4).first { it != Trivia.rightPlace(s) && !s.out[it] }); w-- }
                Trivia.pick(s, Trivia.rightPlace(s))
            } while (Trivia.next(s))
            assertTrue(Trivia.done(s))
            return Trivia.stars(s)
        }
        assertEquals(3, play(0, 0))
        assertEquals(3, play(1, 0))
        assertEquals(2, play(2, 0))
        assertEquals(2, play(0, 3))
        assertEquals(1, play(4, 0))
        assertEquals(1, play(3, 3))
    }

    @Test fun theLevelIsNotDoneBeforeTheLastAnswer() {
        val s = Trivia.create(level(5), 2)
        for (i in 0 until 5) {
            assertFalse(Trivia.done(s))
            for (p in 0 until 4) if (p != Trivia.rightPlace(s)) Trivia.pick(s, p)      // every wrong option, one after the other
            assertEquals(3, s.out.count { it })
            assertNotEquals("again", Trivia.pick(s, Trivia.rightPlace(s)).r)
            Trivia.next(s)
        }
        assertTrue(Trivia.done(s))
        assertEquals(1, Trivia.stars(s))
    }

    @Test fun theSecondWrongAnswerLosesTheContestAndHintsDoNot() {
        val s = Trivia.create(data.trivia[0], 1)
        repeat(3) { Trivia.hint(s) }
        assertFalse(Trivia.lost(s))
        fun wrong() = Trivia.pick(s, (0 until Trivia.OPTIONS).first { it != Trivia.rightPlace(s) && !s.out[it] })
        wrong()
        assertFalse(Trivia.lost(s))
        // the mistakes are counted over the whole contest, not for each question
        Trivia.pick(s, Trivia.rightPlace(s))
        assertTrue(Trivia.next(s))
        wrong()
        assertTrue(Trivia.lost(s))
    }

    @Test fun theCheckCatchesBadQuestions() {
        val bad = TriviaLevel("س", "ص", listOf(
            TriviaQ("س", listOf("أ", "أ", "ب", "ج"), "ش"), TriviaQ("", listOf("أ", "ب", "ج"), ""),
            TriviaQ("سؤال يذكر الجواب نفسه: القدس الشريف", listOf("القدس الشريف", "ب", "ج", "د"), "ش")))
        val errs = Trivia.validate(bad)
        assertTrue(errs.any { it.contains("questions") }, "$errs")
        assertTrue(errs.any { it.contains("repeated options") }, "$errs")
        assertTrue(errs.any { it.contains("options") }, "$errs")
        assertTrue(errs.any { it.contains("gives the answer away") }, "$errs")
    }
}
