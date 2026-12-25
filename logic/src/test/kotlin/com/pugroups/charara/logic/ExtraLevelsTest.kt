package com.pugroups.charara.logic

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** Checks on the data of all the levels, the extra ones included: every board is sound and can be won. */
class ExtraLevelsTest {
    private val data get() = Cases.data

    @Test fun everyWordWheelRiddleSetAndSceneIsSound() {
        for ((i, w) in data.words.withIndex()) assertEquals(emptyList(), Words.validate(w), "word wheel $i ${w.name}")
        for ((i, q) in data.quiz.withIndex()) assertEquals(emptyList(), Quiz.validate(q), "riddle set $i ${q.name}")
        for ((i, h) in data.hidden.withIndex()) assertEquals(emptyList(), Hidden.validate(h, data.things), "scene $i ${h.name}")
        for ((i, m) in data.match.withIndex()) assertEquals(emptyList(), Match.validate(m), "match board $i ${m.name}")
    }

    @Test fun everyLevelOfACountryHasItsOwnNameInThatCountry() {
        for (ch in 0 until data.chapters) {
            val names = data.levelsOf(ch).map { data.levels[it].name }
            assertEquals(names.size, names.toSet().size, "two levels of country $ch have the same name: ${names.groupBy { it }.filter { it.value.size > 1 }.keys}")
        }
    }

    @Test fun everyBoardOfTubesAndBoltsCanBeSolved() {
        for ((single, list) in listOf(false to data.puzzles.water, true to data.puzzles.nuts)) for (cfg in list) {
            val s = StackGen.make(cfg.colors, cfg.cap, cfg.empties, single, cfg.seed, cfg.scramble)
            assertFalse(s.solved, "${cfg.name} starts solved")
            val path = assertNotNull(StackSolver.solve(s, 600000), "no solution found for ${cfg.name}")
            val c = s.copy()
            for (st in path) assertNotNull(c.move(st.from, st.to), "${cfg.name}: the solution has an illegal move")
            assertTrue(c.solved, "${cfg.name}: the solution does not solve it")
        }
    }

    @Test fun everyRectanglesBoardIsMadeFromARealCut() {
        for (cfg in data.puzzles.rects) {
            val s = ShikakuGen.make(cfg.w, cfg.h, cfg.seed, cfg.maxArea)
            assertEquals(cfg.w * cfg.h, s.clue.sum(), "${cfg.name}: the numbers must add up to the grid")
            val cover = IntArray(cfg.w * cfg.h)
            for (b in s.reference) {
                assertEquals(BoxCheck.OK, s.check(b), "${cfg.name}: reference block $b is not allowed")
                for (r in b.r0..b.r1) for (c in b.c0..b.c1) cover[r * cfg.w + c]++
            }
            assertTrue(cover.all { it == 1 }, "${cfg.name}: the reference must cover every cell once")
            assertTrue(s.reference.size >= 5, "${cfg.name}: only ${s.reference.size} blocks")
        }
    }

    @Test fun aGreedyPlayerCanWinEveryMatchBoardSometimes() {
        // two hundred boards: on all cores
        data.match.withIndex().toList().parallelStream().forEach { (i, cfg) ->
            var wins = 0
            val runs = 12
            for (n in 0 until runs) {
                val s = Match.create(cfg.withSeed(1000 + n * 37 + i))
                var guard = 0
                while (s.over.isNullOrEmpty() && guard++ < 200) {
                    val h = Match.hint(s) ?: break
                    Match.swap(s, h.first, h.second)
                }
                if (s.over == "win") wins++
            }
            assertTrue(wins * 100 >= runs * 25, "board $i ${cfg.name} was won only $wins of $runs times by the greedy player")
        }
    }

    @Test fun theCountriesGetHarderOnAverage() {
        // the boards of the match levels use more kinds and moves as the countries go on
        val avgKinds = (0 until data.chapters).map { ch -> data.levelsOf(ch).map { data.levels[it] }.filter { it.type == LevelType.MATCH3 }.map { data.match[it.ref].kinds }.average() }
        assertTrue(avgKinds.last() >= avgKinds.first(), "the last country should be at least as hard as the first: $avgKinds")
    }

    @Test fun eachCountryMixesManyKindsOfLevels() {
        for (ch in 0 until data.chapters) {
            val kinds = data.levelsOf(ch).map { data.levels[it].type }.toSet()
            assertTrue(kinds.size >= 11, "country $ch has only ${kinds.size} kinds of level")
        }
    }
}
