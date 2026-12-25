package com.pugroups.charara.logic

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class StackSortTest {
    @Test fun waterPoursTheWholeTopRunAsFarAsThereIsRoom() {
        val s = StackSort(4, false, listOf(listOf(1, 2, 2), listOf(3, 2), listOf(), listOf(1, 1, 1, 1)))
        // two 2s fit on the 2 of tube 1 (room for two)
        assertEquals(2, s.units(0, 1))
        val m = s.move(0, 1)!!
        assertEquals(2, m.n)
        assertEquals(listOf(1), s.cells(0))
        assertEquals(listOf(3, 2, 2, 2), s.cells(1))
        // a different colour on top: not allowed; a full tube: not allowed
        assertFalse(s.canMove(0, 1))
        assertFalse(s.canMove(0, 3))
        assertTrue(s.canMove(0, 2))
    }

    @Test fun waterStopsWhenTheTargetIsAlmostFull() {
        val s = StackSort(4, false, listOf(listOf(1, 2, 2, 2), listOf(3, 2, 2), listOf()))
        assertEquals(1, s.units(0, 1))              // only one of the three 2s fits: the target has room for one
        s.move(0, 1)
        assertEquals(listOf(1, 2, 2), s.cells(0))
        assertEquals(4, s.cells(1).size)
    }

    @Test fun nutsMoveOneAtATime() {
        val s = StackSort(4, true, listOf(listOf(1, 2, 2), listOf(2), listOf()))
        assertEquals(1, s.units(0, 1))
        s.move(0, 1)
        assertEquals(listOf(1, 2), s.cells(0))
        assertEquals(listOf(2, 2), s.cells(1))
    }

    @Test fun undoPutsEverythingBack() {
        val s = StackSort(4, false, listOf(listOf(1, 2, 2), listOf(3, 2), listOf()))
        val before = (0 until s.count).map { s.cells(it).toList() }
        s.move(0, 1); s.move(1, 2)
        assertEquals(2, s.moves)
        s.undo(); s.undo()
        assertEquals(before, (0 until s.count).map { s.cells(it).toList() })
        assertNull(s.undo())
    }

    @Test fun solvedMeansEveryTubeIsEmptyOrFullOfOneColour() {
        assertTrue(StackSort(3, false, listOf(listOf(1, 1, 1), listOf(), listOf(2, 2, 2))).solved)
        assertFalse(StackSort(3, false, listOf(listOf(1, 1), listOf(1), listOf(2, 2, 2))).solved)
    }

    private fun replay(s: StackSort, steps: List<StackSolver.Step>): Boolean {
        val c = s.copy()
        for (st in steps) if (c.move(st.from, st.to) == null) return false
        return c.solved
    }

    @Test fun generatedPuzzlesAreMixedAndSolvable() {
        for (single in listOf(false, true)) {
            for ((colors, cap, empties) in listOf(Triple(4, 4, 2), Triple(6, 4, 2), Triple(8, 4, 2), Triple(5, 3, 2), Triple(9, 4, 2))) {
                for (seed in 1..6) {
                    val s = StackGen.make(colors, cap, empties, single, seed * 977)
                    assertFalse(s.solved, "seed $seed starts solved")
                    val path = StackSolver.solve(s, 150000)
                    assertNotNull(path, "no solution found: single=$single colors=$colors cap=$cap seed=$seed")
                    assertTrue(replay(s, path), "the solution does not solve it: single=$single colors=$colors seed=$seed")
                }
            }
        }
    }

    @Test fun theSameSeedMakesTheSamePuzzle() {
        val a = StackGen.make(6, 4, 2, false, 4242)
        val b = StackGen.make(6, 4, 2, false, 4242)
        assertEquals((0 until a.count).map { a.cells(it) }, (0 until b.count).map { b.cells(it) })
    }

    @Test fun everyColourHasExactlyCapUnits() {
        val s = StackGen.make(7, 4, 2, true, 99)
        val counts = HashMap<Int, Int>()
        for (i in 0 until s.count) for (c in s.cells(i)) counts[c] = (counts[c] ?: 0) + 1
        assertEquals(7, counts.size)
        assertTrue(counts.values.all { it == 4 })
    }

    @Test fun hintGivesALegalMoveThatKeepsTheGameSolvable() {
        val s = StackGen.make(6, 4, 2, false, 31337)
        var guard = 0
        while (!s.solved && guard++ < 200) {
            val h = assertNotNull(s.hint())
            assertTrue(s.canMove(h.from, h.to), "the hint is not a legal move")
            s.move(h.from, h.to)
        }
        assertTrue(s.solved, "following the hints did not finish the puzzle")
    }

    @Test fun anExtraTubeHelpsAndIsCounted() {
        val s = StackSort(2, false, listOf(listOf(1, 2), listOf(2, 1)))
        assertNull(StackSolver.solve(s))     // two full tubes and no room at all
        s.addTube()
        assertEquals(1, s.added)
        assertNotNull(StackSolver.solve(s))
    }

    @Test fun aDeadEndIsSeenAndABoughtTubeSavesIt() {
        val pz = Cases.data.puzzles
        var ends = 0; var saved = 0
        for ((single, all) in listOf(false to pz.water, true to pz.nuts)) for (c in all.filterIndexed { i, _ -> i % 4 == 0 }) {
            val s = StackGen.make(c.colors, c.cap, c.empties, single, c.seed, c.scramble)
            assertFalse(s.dead(), "level ${c.name} is dead from the start")
            assertTrue(StackSolver.solve(s) != null, "level ${c.name} cannot be solved without a bought tube")
            val rng = Rng(c.seed)
            repeat(80) {
                if (s.solved || s.dead()) return@repeat
                val m = (0 until s.count).flatMap { a -> (0 until s.count).filter { s.canMove(a, it) && !s.isDone(a) }.map { a to it } }
                if (m.isNotEmpty()) { val (a, b) = m[rng.int(m.size)]; s.move(a, b) }
            }
            if (!s.dead()) continue
            ends++
            assertTrue(StackSolver.solve(s) == null)
            val n = s.rescue(StackSort.MORE)
            if (n > 0) { repeat(n) { s.addTube() }; assertTrue(StackSolver.solve(s) != null); saved++ }
        }
        assertTrue(ends > 5, "dead ends $ends"); assertTrue(saved > 3, "saved $saved")
    }
}
