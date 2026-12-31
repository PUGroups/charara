package com.pugroups.charara.logic

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PlanksTest {
    @Test fun everyPlankLevelCanBeCleared() {
        for (ref in 0 until PlankCfg.COUNT) {
            val started = System.currentTimeMillis()
            val p = PlankGen.make(PlankCfg.of(ref))
            println("planks $ref: ${System.currentTimeMillis() - started} ms, ${p.joints.size} screws")
            val g = PlankGame(p)
            for ((j, h) in p.solution) assertTrue(g.tap(j, h), "level $ref: screw $j cannot move")
            assertTrue(g.won, "level $ref is not cleared")
        }
    }

    @Test fun aScrewPutAwayCanBeMovedAgain() {
        val p = PlankGen.make(PlankCfg.of(0))
        val g = PlankGame(p)
        val j = p.joints.first { g.holds(it) }
        assertTrue(g.tap(j, -1))
        assertTrue(g.parked(-1) && -1 !in g.freeHoles())
        assertTrue(g.tap(-1, -2))
        assertTrue(-1 in g.freeHoles() && -2 !in g.freeHoles())
        assertTrue(!g.tap(-1, -1), "there is no screw left in that hole")
        assertTrue(!g.screwed(j))
    }

    private fun p(x: Int, y: Int) = y * 4 + x
    private fun game(vararg boards: Plank) = PlankGame(PlankPuzzle(PlankCfg(boards.size, 3, 1), boards.toList(), emptyList()))

    @Test fun aLooseBoardHangsStraightWhenNothingIsInItsWay() {
        val g = game(Plank(p(0, 0), p(2, 0), 0))
        g.tap(p(2, 0), -1)
        assertEquals(90, g.angle[0])
        assertTrue(g.over(0, p(0, 2)) && !g.over(0, p(2, 0)))
    }

    @Test fun aScrewStopsASwingingBoard() {
        // the second board's screw stands under the first one, on its way down
        val g = game(Plank(p(0, 0), p(2, 0), 0), Plank(p(1, 1), p(3, 1), 1))
        g.tap(p(2, 0), -1)
        assertTrue(g.leans(0) && g.angle[0] in 5..40, "it rests on the screw at ${g.angle[0]} degrees")
        // the screw goes: the board swings on
        g.tap(p(1, 1), -2)
        assertEquals(90, g.angle[0])
    }

    @Test fun aScrewPutAwayInTheBoardStopsItToo() {
        val g = game(Plank(p(0, 0), p(2, 0), 0), Plank(p(1, 1), p(3, 1), 1))
        g.tap(p(3, 1), -1); g.tap(p(1, 1), -2)
        g.tap(-2, p(1, 1))
        g.tap(p(2, 0), -3)
        assertTrue(g.leans(0))
    }

    @Test fun onlyBoardsOfOneColourStopEachOther() {
        for (layer in 0..1) {
            // an upright board between two screws, clear of its own ends' reach, on the way of the long one
            val g = game(Plank(p(0, 1), p(3, 1), 0), Plank(p(1, 2), p(2, 4), layer))
            g.tap(p(1, 2), -1)      // its upper end is free: it hangs from below and turns away or leans
            g.tap(p(3, 1), -2)
            if (layer == 1) assertEquals(90, g.angle[0])
        }
        val g = game(Plank(p(0, 0), p(3, 0), 0), Plank(p(0, 2), p(2, 2), 0))
        g.tap(p(3, 0), -1)
        assertTrue(g.leans(0) && !g.won)
    }

    /** Whatever is played, no board comes to rest inside a screw or a board of its colour. */
    @Test fun nothingRestsInsideAnotherThing() {
        val rng = Rng(11)
        for (ref in 0 until PlankCfg.COUNT) {
            val z = PlankGen.make(PlankCfg.of(ref))
            repeat(5) {
                val g = PlankGame(z)
                var n = 0
                while (!g.won && !g.lost && n++ < 60) {
                    val js = z.joints.filter { g.holds(it) }.ifEmpty { g.moved.values.toList() }
                    val hs = g.freeHoles()
                    g.tap(js[rng.int(js.size)], hs[rng.int(hs.size)])
                    for (i in z.planks.indices) for (j in z.joints)
                        if (g.present(i) && (g.screwed(j) || g.parked(j)) && (g.free(i) || (z.planks[i].a != j && z.planks[i].b != j)))
                            assertTrue(!g.over(i, j), "level $ref: board $i lies in the screw at $j")
                }
            }
        }
    }

    @Test fun aBoughtHoleSavesTheLevel() {
        var saved = 0
        for (ref in 0 until PlankCfg.COUNT step 3) {
            val g = PlankGame(PlankGen.make(PlankCfg.of(ref)))
            var guard = 0
            while (!g.won && !g.lost && guard++ < 60) g.tap(g.puzzle.joints.firstOrNull { g.holds(it) } ?: break, g.freeHoles().first())
            if (!g.lost) continue
            val n = g.rescue(PlankCfg.MORE)
            if (n == 0) continue
            g.spare += n
            for ((j, h) in g.solve(700)!!) assertTrue(g.tap(j, h))
            assertTrue(g.won); saved++
        }
        assertTrue(saved > 5, "saved $saved")
    }
}
